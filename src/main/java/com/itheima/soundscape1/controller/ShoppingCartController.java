package com.itheima.soundscape1.controller;

import com.itheima.soundscape1.dto.CartItemDTO;
import com.itheima.soundscape1.service.ShoppingCartService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;
import java.util.List;

@RestController
@RequestMapping("/api/cart")
@CrossOrigin
public class ShoppingCartController {

    @Autowired
    private ShoppingCartService cartService;

    @GetMapping
    public List<CartItemDTO> getCartItems(@RequestParam Long userId) {
        return cartService.getCartItems(userId);
    }

    @PostMapping("/add")
    public CartItemDTO addToCart(
            @RequestParam Long userId,
            @RequestParam Long productId,
            @RequestParam(defaultValue = "1") Integer quantity,
            @RequestParam(required = false) Long variantId,
            @RequestParam(required = false) String color,
            @RequestParam(required = false) String size) {
        return cartService.addToCart(userId, productId, quantity, variantId, color, size);
    }

    @PutMapping("/{id}/quantity")
    public void updateQuantity(
            @PathVariable Long id,
            @RequestParam Integer quantity) {
        cartService.updateCartItemQuantity(id, quantity);
    }

    @DeleteMapping("/{id}")
    public void removeCartItem(@PathVariable Long id) {
        cartService.removeCartItem(id);
    }

    @DeleteMapping("/clear")
    public void clearCart(@RequestParam Long userId) {
        cartService.clearCart(userId);
    }

    @DeleteMapping("/selected")
    public void removeSelectedItems(
            @RequestParam Long userId,
            @RequestBody List<Long> itemIds) {
        cartService.removeSelectedItems(userId, itemIds);
    }
}