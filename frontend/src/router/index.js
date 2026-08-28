// index.js (路由配置更新)
import Vue from 'vue';
import VueRouter from 'vue-router';
import { permissionGuard } from './permissionGuard';

Vue.use(VueRouter);

const routes = [
    // 独立页面路由 (无全局布局)
    {
        path: '/login',
        name: 'Login',
        component: () => import('@/view/AuthView.vue'),
        meta: { public: true }
    },
    {
        path: '/register',
        name: 'Register',
        component: () => import('@/view/AuthView.vue'),
        meta: { public: true }
    },
    {
        path: '/test-websocket',
        name: 'TestWebSocket',
        component: () => import('@/view/TestWebSocket.vue'),
        meta: { public: true }
    },
    // 注释掉原来的登录注册页面路由
    // {
    //     path: '/login',
    //     name: 'Login',
    //     component: () => import('@/view/LoginView.vue'),
    //     meta: { public: true }
    // },
    // {
    //     path: '/register',
    //     name: 'Register',
    //     component: () => import('@/view/RegisterView.vue'),
    //     meta: { public: true }
    // },
    // 403 权限不足页面
    {
        path: '/403',
        name: 'Forbidden',
        component: () => import('@/view/Error403.vue'),
        meta: { public: true }
    },
    // 404 页面不存在
    {
        path: '*',
        name: 'NotFound',
        component: () => import('@/view/Error404.vue'),
        meta: { public: true }
    },

    // 管理后台路由 (独立布局)
    {
        path: '/admin',
        redirect: '/admin/dashboard',
        component: () => import('@/components/AdminLayout.vue'),
        children: [
            {
                path: 'dashboard',
                name: 'AdminDashboard',
                component: () => import('@/view/DashboardView.vue'),
            },
            {
                path: 'user',
                name: 'AdminUser',
                component: () => import('@/view/UserManagement.vue'),
            },
            {
                path: 'admin-management',
                name: 'AdminManagement',
                component: () => import('@/view/AdminManagement.vue'),
            },

            {
                path: 'music',
                name: 'AdminMusic',
                component: () => import('@/view/MusicManagement.vue'),
            },
            {
                path: 'music/songs',
                name: 'AdminMusicSongs',
                component: () => import('@/view/SongManagement.vue'),
            },
            {
                path: 'social/content',
                name: 'AdminSocialContent',
                component: () => import('@/view/ContentManagement.vue'),
            },
            {
                path: 'social/report',
                name: 'AdminSocialReport',
                component: () => import('@/view/ReportManagement.vue'),
            },
            {
                path: 'social/topic',
                name: 'AdminSocialTopic',
                component: () => import('@/view/TopicManagement.vue'),
            },
            {
                path: 'social/event',
                name: 'AdminSocialEvent',
                component: () => import('@/view/EventManagement.vue'),
            },
            {
                path: 'shop/application',
                name: 'AdminShopApplication',
                component: () => import('@/view/ShopApplicationManagement.vue'),
            },
            {
                path: 'shop/status',
                name: 'AdminShopStatus',
                component: () => import('@/view/ShopStatusManagement.vue'),
            },
            {
                path: 'shop/brand',
                name: 'AdminShopBrand',
                component: () => import('@/view/BrandManagement.vue'),
            },
            {
                path: 'order',
                name: 'AdminOrder',
                component: () => import('@/view/OrderManagement.vue'),
            },
            {
                path: 'copyright',
                name: 'AdminCopyright',
                component: () => import('@/view/CopyrightManagement.vue'),
            }
        ]
    },

    // 管理后台登录页
    {
        path: '/admin/login',
        name: 'AdminLogin',
        component: () => import('@/view/AdminLogin.vue'),
        meta: { public: true }
    },

    // 商家后台路由 (独立布局)
    {
        path: '/merchant',
        redirect: '/merchant/dashboard',
        component: () => import('@/components/MerchantLayout.vue'),
        children: [
            {
                path: 'dashboard',
                name: 'MerchantDashboard',
                component: () => import('@/view/MerchantDashboard.vue'),
            },
            {
                path: 'products',
                name: 'MerchantProducts',
                component: () => import('@/view/MerchantProductManagement.vue'),
            },
            {
                path: 'orders',
                name: 'MerchantOrders',
                component: () => import('@/view/OrderManagement.vue'),
                meta: { isMerchant: true }
            },
            {
                path: 'statistics',
                name: 'MerchantStatistics',
                component: () => import('@/view/MerchantDataStatistics.vue'),
            },
            {
                path: 'settings',
                name: 'MerchantSettings',
                component: () => import('@/view/MerchantShopSettings.vue'),
            },

        ]
    },

    // 商家登录页 (已移除，改为在个人页面直接进入)
    // {
    //     path: '/merchant/login',
    //     name: 'MerchantLogin',
    //     component: () => import('@/view/MerchantLogin.vue'),
    //     meta: { public: true }
    // },

    // 需要全局布局的路由 (前台用户路由)
    {
        path: '/',
        component: () => import('@/components/Layout.vue'),
        children: [
            {
                path: '',
                redirect: '/home',
            },
            {
                path: 'home',
                name: 'Home',
                component: () => import('@/view/HomeView.vue'),
            },
            {
                path: 'rank',
                name: 'Rank',
                component: () => import('@/view/RankView.vue'),
            },
            {
                path: 'recommend',
                name: 'Recommend',
                component: () => import('@/view/RecommendView.vue'),
            },
            {
                path: 'shop',
                name: 'Shop',
                component: () => import('@/view/ShopView.vue'),
            },
            {
                path: 'shop/:shopName',
                name: 'ShopDetail',
                component: () => import('@/view/ShopDetailView.vue'),
                props: true
            },
            {
                path: 'cart',
                name: 'Cart',
                component: () => import('@/view/CartView.vue'),
            },
            {
                path: 'product/:id',
                name: 'Product',
                component: () => import('@/view/ProductView.vue'),
                props: true
            },
            {
                path: 'payment',
                name: 'Payment',
                component: () => import('@/view/PaymentView.vue'),
            },
            {
                path: 'payment-success',
                name: 'PaymentSuccess',
                component: () => import('@/view/PaymentSuccessView.vue'),
            },
            {
                path: 'orders',
                name: 'Orders',
                component: () => import('@/view/OrderView.vue'),
            },

            {
                path: 'mylike',
                name: 'MyLike',
                component: () => import('@/view/MylikeView.vue'),
            },
            {
                path: 'musician',
                name: 'Musician',
                component: () => import('@/view/MusicianView.vue'),
            },
            {
                path: 'musician/:id',
                name: 'MusicianDetail',
                component: () => import('@/view/MusicianDetail.vue'),
            },
            {
                path: 'player/:id',
                name: 'Player',
                component: () => import('@/view/PlayerView.vue'),
            },
            {
                path: 'playlist/:id',
                name: 'PlaylistDetail',
                component: () => import('@/view/PlaylistDetailView.vue'),
            },
            {
                path: '/playlists/more',
                name: 'PlaylistMore',
                component: () => import('@/view/PlaylistMoreView.vue'),
            },


            // 新增个人中心路由
            {
                path: 'personal',
                name: 'Personal',
                component: () => import('@/view/PersonalView.vue'),
            },
            {
                path: 'profile/:id',
                name: 'UserProfile',
                component: () => import('@/view/PersonalView.vue'),
                props: true
            },
            // 新增社区路由
            {
                path: 'community',
                name: 'Community',
                component: () => import('@/view/CommunityView.vue'),
            },
            // 新增动态详情路由
            {
                path: 'post/:id',
                name: 'PostDetail',
                component: () => import('@/view/PostDetailView.vue'),
                props: true
            },
            // 新增热门话题路由
            {
                path: 'hot-topics',
                name: 'HotTopics',
                component: () => import('@/view/HotTopicsView.vue'),
            },
            // 新增聊天页面路由
            {
                path: 'chat',
                name: 'Chat',
                component: () => import('@/view/ChatView.vue'),
            },
            // 新增票务路由
            {
                path: 'tickets',
                name: 'Tickets',
                component: () => import('@/view/TicketsView.vue'),
            },
            // 新增票务详情路由
            {
                path: 'ticket/:id',
                name: 'TicketDetail',
                component: () => import('@/view/TicketDetail.vue'),
                props: true
            },
            // 新增最近听歌路由
            {
                path: 'recent',
                name: 'Recent',
                component: () => import('@/view/RecentView.vue'),
            },
            // 新增我的关注路由
            {
                path: 'following',
                name: 'Following',
                component: () => import('@/view/FollowingView.vue'),
            },
            // 新增音乐活动路由
            {
                path: 'events',
                name: 'Events',
                component: () => import('@/view/EventsView.vue'),
            },
            // 新增搜索页面路由
            {
                path: 'search',
                name: 'Search',
                component: () => import('@/view/SearchView.vue'),
            },
            // 新增创作者上传页面路由
            {
                path: 'creator/upload',
                name: 'CreatorUpload',
                component: () => import('@/view/CreatorUpload.vue'),
            },

            // 新增设置页面路由
            {
                path: 'settings',
                name: 'Settings',
                component: () => import('@/view/SettingsView.vue'),
            },
            // 新增通知页面路由
            {
                path: 'notifications',
                name: 'Notifications',
                component: () => import('@/view/NotificationsView.vue'),
            },
            // 新增品牌详情页面路由
            {
                path: 'brand/:id',
                name: 'BrandDetail',
                component: () => import('@/view/BrandDetail.vue'),
                props: true
            },
        ]
    }
];

const router = new VueRouter({
    mode: 'history',
    base: process.env.BASE_URL,
    routes
});

// 应用权限守卫
permissionGuard(router);

export default router;