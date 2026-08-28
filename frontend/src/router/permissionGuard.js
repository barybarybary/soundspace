// 导入权限检查函数
import store from '@/store';

/**
 * 路由权限守卫
 */
export function permissionGuard(router) {
  // 存储当前正在进行的导航
  let pendingNavigation = null;

  router.beforeEach((to, from, next) => {
    try {
      // 检查是否是重复导航
      if (to.fullPath === from.fullPath) {
        // 只有当完全相同的完整路径（包括查询参数）时才阻止
        console.log('检测到重复导航，已阻止:', to.fullPath);
        // 使用next(false)阻止导航到相同路径
        next(false);
        return;
      }

      // 检查是否是从登录页重定向到首页的情况
      if (from.path === '/login' && to.path === '/home') {
        console.log('从登录页跳转到首页，直接放行');
        // 直接放行，避免循环重定向
        next();
        return;
      }

      // 检查是否是从admin登录页重定向到admin仪表盘的情况
      if (from.path === '/admin/login' && to.path === '/admin/dashboard') {
        console.log('从admin登录页跳转到admin仪表盘，直接放行');
        // 直接放行，避免循环重定向
        next();
        return;
      }

      // 检查是否有正在进行的导航
      if (pendingNavigation) {
        console.log('检测到正在进行的导航，将取消当前导航并开始新导航:', to.fullPath);
        // 清除 pending 标记以允许新导航
        pendingNavigation = null;
        next();
        return;
      }

      // 标记导航开始
      pendingNavigation = to.fullPath;

      // 检查是否是公开路由
      const isPublic = to.meta && to.meta.public;
      
      // 检查用户是否登录（从localStorage和store双重检查）
      let isLoggedIn = store.state.currentUser !== null;
      if (!isLoggedIn) {
        // 从localStorage检查用户是否登录
        const userStr = localStorage.getItem('user');
        if (userStr) {
          try {
            const user = JSON.parse(userStr);
            isLoggedIn = user.id !== undefined;
          } catch (e) {
            console.error('解析用户信息失败:', e);
          }
        }
        // 检查管理员是否登录
        if (!isLoggedIn) {
          const adminStr = localStorage.getItem('admin');
          if (adminStr) {
            try {
              const admin = JSON.parse(adminStr);
              isLoggedIn = admin.id !== undefined;
              console.log('检测到管理员登录状态');
            } catch (e) {
              console.error('解析管理员信息失败:', e);
            }
          }
        }
        // 如果仍未登录，检查是否有临时用户信息
        if (!isLoggedIn) {
          const tempUserStr = localStorage.getItem('tempUser');
          if (tempUserStr) {
            try {
              const tempUser = JSON.parse(tempUserStr);
              isLoggedIn = tempUser.id !== undefined;
              // 如果找到临时用户信息，恢复到正式用户信息
              if (isLoggedIn) {
                localStorage.setItem('user', tempUserStr);
                localStorage.removeItem('tempUser');
                console.log('从临时用户信息恢复登录状态');
              }
            } catch (e) {
              console.error('解析临时用户信息失败:', e);
            }
          }
        }
      }

      // 如果是公开路由，直接放行
      if (isPublic) {
        next();
        return;
      }

      // 如果不是公开路由且用户未登录，根据访问的页面类型重定向到相应的登录页面
      if (!isLoggedIn) {
        console.log('用户未登录，重定向到登录页面');
        // 如果访问的是管理员页面，重定向到管理员登录页面
        if (to.path.startsWith('/admin/')) {
          next({
            path: '/admin/login',
            query: { redirect: to.fullPath }
          });
        } else {
          next({
            path: '/login',
            query: { redirect: to.fullPath }
          });
        }
        return;
      }

      // 路由全部放行
      next();
    } catch (error) {
      console.error('路由守卫执行错误:', error);
      // 确保无论如何都能继续导航，避免应用卡死
      pendingNavigation = null;
      next();
    }
  });

  // 导航完成后清除标记
  router.afterEach(() => {
    pendingNavigation = null;
  });
}

/**
 * 动态生成可访问的路由列表（开发阶段）
 * 开发阶段返回所有路由，不进行权限过滤
 * @param {Array} routes - 完整路由配置
 * @param {string} role - 用户角色（开发阶段忽略）
 * @returns {Array} - 所有路由列表
 */
export function filterRoutesByPermission(routes, role) {
  if (!routes || !Array.isArray(routes)) {
    return [];
  }

  // 开发阶段：返回所有路由，不进行权限过滤
  console.log('开发阶段 - 路由过滤全部放行，共', routes.length, '个路由');

  // 确保子路由也全部保留
  return routes.map(route => {
    const routeCopy = { ...route };
    if (routeCopy.children && routeCopy.children.length > 0) {
      routeCopy.children = filterRoutesByPermission(routeCopy.children, role);
    }
    return routeCopy;
  });
}