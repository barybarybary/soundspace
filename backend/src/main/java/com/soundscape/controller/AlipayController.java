package com.soundscape.controller;

import com.alipay.api.AlipayClient;
import com.alipay.api.internal.util.AlipaySignature;
import com.alipay.api.request.AlipayTradePagePayRequest;
import com.alipay.api.request.AlipayTradeQueryRequest;
import com.alipay.api.response.AlipayTradeQueryResponse;
import com.soundscape.config.AlipayConfig;
import com.soundscape.entry.Order;
import com.soundscape.entry.OrderStatus;
import com.soundscape.service.OrderService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.*;

import java.io.IOException;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.Map;

@Slf4j
@RestController
@RequestMapping("/api/alipay")
@RequiredArgsConstructor
public class AlipayController {

    private final AlipayClient alipayClient;
    private final AlipayConfig alipayConfig;
    private final OrderService orderService;

    /**
     * 电脑网站支付接口（返回支付表单）
     * 允许 PENDING 和 WAITING_PAYMENT 状态的订单发起支付
     */
    @GetMapping("/pay/{orderNumber}")
    public void pay(@PathVariable String orderNumber, HttpServletResponse response) throws Exception {
        // 1. 查询订单并校验状态
        Order order = orderService.findByOrderNumber(orderNumber);

        // 允许支付的状态：PENDING（待支付） 或 WAITING_PAYMENT（货到付款确认收货后待付款）
        boolean isPayable = (order.getStatus() == OrderStatus.PENDING || order.getStatus() == OrderStatus.WAITING_PAYMENT);
        if (!isPayable) {
            throw new RuntimeException("订单状态不可支付，当前状态：" + order.getStatus());
        }

        // 检查订单是否过期
        if (order.getExpiredAt().isBefore(LocalDateTime.now())) {
            throw new RuntimeException("订单已过期，请重新下单或联系商家");
        }

        // ========== 模拟支付模式 ==========
        // alipay.enabled=false（默认）时不接真实支付宝：直接标记支付成功并跳转支付成功页，
        // 便于本地完整演示「下单 → 支付 → 订单流转」；配置沙箱/商户密钥并置 enabled=true 走真实支付宝。
        if (!alipayConfig.isEnabled()) {
            log.info("[模拟支付] 订单 {} 直接标记支付成功，金额：{}", orderNumber, order.getFinalAmount());
            orderService.payOrder(orderNumber, "TRADE_SUCCESS");
            String mockRedirect = alipayConfig.getFrontReturnUrl();
            mockRedirect += (mockRedirect.contains("?") ? "&" : "?") + "paymentSuccess=true&orderNumber=" + orderNumber;
            response.sendRedirect(mockRedirect);
            return;
        }

        // 2. 构造支付宝请求
        AlipayTradePagePayRequest request = new AlipayTradePagePayRequest();
        request.setReturnUrl(alipayConfig.getFrontReturnUrl());
        request.setNotifyUrl(alipayConfig.getNotifyUrl());

        String outTradeNo = order.getOrderNumber();
        String totalAmount = order.getFinalAmount().toString();
        String subject = "订单支付-" + order.getOrderNumber();

        String bizContent = "{" +
                "\"out_trade_no\":\"" + outTradeNo + "\"," +
                "\"product_code\":\"FAST_INSTANT_TRADE_PAY\"," +
                "\"total_amount\":" + totalAmount + "," +
                "\"subject\":\"" + subject + "\"" +
                "}";
        request.setBizContent(bizContent);

        log.info("发起支付宝支付，订单号：{}，金额：{}，订单状态：{}", outTradeNo, totalAmount, order.getStatus());

        String form = alipayClient.pageExecute(request).getBody();
        response.setContentType("text/html;charset=utf-8");
        response.getWriter().write(form);
        response.getWriter().flush();
    }

    /**
     * 支付宝异步通知接口（POST）
     */
    @PostMapping("/notify")
    public String notify(HttpServletRequest request) {
        log.info("======== 收到支付宝异步通知 ========");

        Map<String, String> params = getParamsFromRequest(request);
        log.info("异步通知参数：{}", params);

        // 1. 签名验证
        boolean signVerified = false;
        try {
            log.info("开始验证签名，使用的支付宝公钥：{}", alipayConfig.getFormattedAlipayPublicKey());
            signVerified = AlipaySignature.rsaCheckV1(
                    params,
                    alipayConfig.getFormattedAlipayPublicKey(),
                    "UTF-8",
                    "RSA2"
            );
            log.info("签名验证结果：{}", signVerified);
        } catch (Exception e) {
            log.error("签名验证过程发生异常", e);
            return "failure";
        }

        if (!signVerified) {
            log.error("签名验证失败，返回 failure");
            return "failure";
        }
        log.info("签名验证成功");

        // 2. 验证 app_id
        String appId = params.get("app_id");
        log.info("通知中的 app_id：{}，配置的 app_id：{}", appId, alipayConfig.getAppId());
        if (!alipayConfig.getAppId().equals(appId)) {
            log.error("应用ID不匹配，通知可能是伪造的，返回 failure");
            return "failure";
        }
        log.info("app_id 验证通过");

        // 3. 提取关键参数
        String outTradeNo = params.get("out_trade_no");
        String tradeNo = params.get("trade_no");
        String tradeStatus = params.get("trade_status");
        log.info("订单号：{}，支付宝交易号：{}，交易状态：{}", outTradeNo, tradeNo, tradeStatus);

        // 4. 处理支付成功
        if ("TRADE_SUCCESS".equals(tradeStatus) || "TRADE_FINISHED".equals(tradeStatus)) {
            log.info("订单 {} 支付成功，开始调用 orderService.payOrder", outTradeNo);
            try {
                orderService.payOrder(outTradeNo, tradeStatus);
                log.info("订单 {} 状态更新成功", outTradeNo);
            } catch (Exception e) {
                log.error("更新订单状态失败", e);
                return "failure";
            }
        } else {
            log.info("交易状态 {} 无需处理", tradeStatus);
        }

        log.info("异步通知处理完成，返回 success");
        return "success";
    }

    /**
     * 同步回调接口：主动查询支付宝交易状态并更新订单，然后重定向到前端订单页面
     */
    @GetMapping("/return")
    public void returnUrl(HttpServletRequest request, HttpServletResponse response) throws IOException {
        String orderNumber = request.getParameter("out_trade_no");
        log.info("支付宝同步回调，订单号：{}", orderNumber);

        // 主动查询支付宝交易状态并同步更新订单
        if (orderNumber != null && !orderNumber.isEmpty()) {
            AlipayTradeQueryRequest queryRequest = new AlipayTradeQueryRequest();
            queryRequest.setBizContent("{\"out_trade_no\":\"" + orderNumber + "\"}");
            try {
                AlipayTradeQueryResponse queryResponse = alipayClient.execute(queryRequest);
                log.info("主动查询结果：tradeStatus={}, success={}", queryResponse.getTradeStatus(), queryResponse.isSuccess());

                if (queryResponse.isSuccess() && "TRADE_SUCCESS".equals(queryResponse.getTradeStatus())) {
                    // 同步更新订单状态（幂等，多次调用不会重复更新）
                    orderService.payOrder(orderNumber, queryResponse.getTradeStatus());
                    log.info("同步回调中已更新订单 {} 状态为已支付", orderNumber);
                } else {
                    log.warn("主动查询未成功或交易状态非TRADE_SUCCESS，订单号：{}", orderNumber);
                }
            } catch (Exception e) {
                log.error("同步查询支付宝交易状态失败，订单号：{}", orderNumber, e);
            }
        }

        // 重定向到前端订单页面，携带支付成功参数和订单号
        String redirectUrl = alipayConfig.getFrontReturnUrl();
        redirectUrl += (redirectUrl.contains("?") ? "&" : "?") + "paymentSuccess=true&orderNumber=" + orderNumber;
        log.info("支付宝同步回调，重定向至：{}", redirectUrl);
        response.sendRedirect(redirectUrl);
    }

    /**
     * 提取请求参数为Map
     */
    private Map<String, String> getParamsFromRequest(HttpServletRequest request) {
        Map<String, String> params = new HashMap<>();
        Map<String, String[]> requestParams = request.getParameterMap();
        for (String name : requestParams.keySet()) {
            String[] values = requestParams.get(name);
            String valueStr = String.join(",", values);
            params.put(name, valueStr);
        }
        return params;
    }
}