// 权限常量定义
export const ROLES = {
  ADMIN: 'admin',
  MERCHANT: 'merchant',
  USER: 'user'
};

// 权限路由映射
export const PERMISSIONS = {
  // 管理员权限
  [ROLES.ADMIN]: {
    routes: [
      '/admin/dashboard',
      '/admin/users',
      '/admin/creators',
      '/admin/products',
      '/admin/orders',
      '/admin/settings',
      '/admin/analytics'
    ],
    actions: [
      'manage_users',
      'manage_creators',
      'manage_products',
      'manage_orders',
      'view_analytics',
      'update_settings'
    ]
  },
  // 商家权限
  [ROLES.MERCHANT]: {
    routes: [
      '/merchant/dashboard',
      '/merchant/products',
      '/merchant/orders',
      '/merchant/analytics',
      '/merchant/profile'
    ],
    actions: [
      'manage_own_products',
      'view_own_orders',
      'view_own_analytics',
      'update_own_profile'
    ]
  },
  // 普通用户权限
  [ROLES.USER]: {
    routes: [
      '/',
      '/discover',
      '/shop',
      '/order',
      '/profile'
    ],
    actions: [
      'browse_products',
      'place_orders',
      'update_own_profile',
      'upload_music' // 普通用户可以上传音乐
    ]
  }
};

/**
 * 检查用户是否有权限访问指定路由
 * @param {string} role - 用户角色
 * @param {string} routePath - 路由路径
 * @returns {boolean} - 是否有权限
 */
export function hasRoutePermission(role, routePath) {
  if (!PERMISSIONS[role]) {
    return false;
  }
  
  // 检查是否精确匹配
  if (PERMISSIONS[role].routes.includes(routePath)) {
    return true;
  }
  
  // 检查是否为子路由（以父路径开头）
  return PERMISSIONS[role].routes.some(path => 
    routePath.startsWith(path + '/')
  );
}

/**
 * 检查用户是否有权限执行指定操作
 * @param {string} role - 用户角色
 * @param {string} action - 操作名称
 * @returns {boolean} - 是否有权限
 */
export function hasActionPermission(role, action) {
  if (!PERMISSIONS[role]) {
    return false;
  }
  
  return PERMISSIONS[role].actions.includes(action);
}

/**
 * 获取用户可访问的路由列表
 * @param {string} role - 用户角色
 * @returns {Array} - 可访问的路由列表
 */
export function getAccessibleRoutes(role) {
  if (!PERMISSIONS[role]) {
    return [];
  }
  
  return PERMISSIONS[role].routes;
}

/**
 * 获取用户角色
 * @returns {string} - 用户角色
 */
export function getUserRole() {
  try {
    const userInfo = localStorage.getItem('userInfo');
    if (userInfo) {
      const user = JSON.parse(userInfo);
      return user.role || ROLES.USER;
    }
    return ROLES.USER;
  } catch (error) {
    console.error('获取用户角色失败:', error);
    return ROLES.USER;
  }
}