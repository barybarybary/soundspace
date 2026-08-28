import Vue from 'vue';
import Vuex from 'vuex';
import {
    formatDuration,
    cleanDurationData,
    formatSongForPlaylist,
    isSongEqual
} from '@/utils/songUtils';
import {
    addSongToPlaylist,
    removeSongFromPlaylist,
    deduplicatePlaylist,
    getNextSong,
    getPrevSong
} from '@/utils/playlistUtils';

Vue.use(Vuex);

// 从localStorage加载保存的状态
const loadSavedState = () => {
    try {
        const savedState = localStorage.getItem('musicPlayerState');
        if (savedState) {
            const parsed = JSON.parse(savedState);
            return {
                ...parsed,
                audio: null,
                playMode: parsed.playMode || 'sequence',
                playlist: (parsed.playlist || []).map(song => formatSongForPlaylist(song))
            };
        }
    } catch (e) {
        console.error('Failed to load saved state:', e);
    }
    return {
        playMode: 'sequence',
        playlist: []
    };
};

// 从localStorage加载用户状态
const loadUserState = () => {
    try {
        const userState = localStorage.getItem('userState');
        if (userState) {
            return JSON.parse(userState);
        }
    } catch (e) {
        console.error('Failed to load user state:', e);
    }
    return {
        currentUser: null,
        currentUserType: null,
        userLoginTime: null
    };
};

// 从localStorage加载通知状态
const loadNotificationsState = () => {
    try {
        const notificationsState = localStorage.getItem('notificationsState');
        if (notificationsState) {
            const parsed = JSON.parse(notificationsState);
            // 确保notifications是数组
            if (Array.isArray(parsed.notifications)) {
                return parsed;
            }
        }
    } catch (e) {
        console.error('Failed to load notifications state:', e);
    }
    return {
        notifications: []
    };
};

export default new Vuex.Store({
    state: {
        currentSong: null,
        isPlaying: false,
        audio: null,
        sidebarExpanded: false,
        currentTime: 0,
        totalTime: 0,
        volume: 80,
        isMuted: false,
        playMode: 'sequence',
        playlist: [],
        ...loadSavedState(),
        ...loadUserState(),
        chatConversations: [],
        targetChatUser: null,
        notifications: [],
        ...loadNotificationsState(),
        deliveryMethods: ['快递'],
        wsConnected: false,
    },

    getters: {
        formatDuration: () => formatDuration,
        cleanDurationData: () => cleanDurationData,
        formatSongForPlaylist: () => formatSongForPlaylist,
        isSongEqual: () => isSongEqual,

        progressPercent: state => {
            if (state.totalTime === 0) return 0;
            return Math.min((state.currentTime / state.totalTime) * 100, 100);
        },

        nextSong: state => {
            return getNextSong(state.playlist, state.currentSong, state.playMode);
        },

        prevSong: state => {
            return getPrevSong(state.playlist, state.currentSong, state.playMode);
        },

        unreadNotificationCount: state => {
            // 确保notifications是数组
            if (!Array.isArray(state.notifications)) {
                return 0;
            }
            return state.notifications.filter(notification => {
                // 兼容 isRead 和 read 字段
                return !notification.isRead && !notification.read;
            }).length;
        },

        getNotificationById: state => id => {
            return state.notifications.find(notification => notification.id === id);
        },

        getDeliveryMethods: state => {
            return state.deliveryMethods;
        },

        // 判断是否为官方商家（基于 userType）
        isPlatformMerchant: state => {
            return state.currentUser?.userType === 'official_merchant';
        }
    },

    mutations: {
        setCurrentSong(state, song) {
            if (!song) {
                state.currentSong = null;
                return;
            }
            state.currentSong = formatSongForPlaylist(song);
            this.commit('saveState');
        },
        setIsPlaying(state, isPlaying) {
            state.isPlaying = isPlaying;
            this.commit('saveState');
        },
        setAudio(state, audio) {
            state.audio = audio;
        },
        setSidebarExpanded(state, expanded) {
            state.sidebarExpanded = expanded;
            this.commit('saveState');
        },
        setCurrentTime(state, time) {
            state.currentTime = time;
            this.commit('saveState');
        },
        setTotalTime(state, time) {
            state.totalTime = time;
            this.commit('saveState');
        },
        setVolume(state, volume) {
            state.volume = volume;
            this.commit('saveState');
        },
        setIsMuted(state, isMuted) {
            state.isMuted = isMuted;
            this.commit('saveState');
        },
        resetAudioState(state) {
            state.currentTime = 0;
            state.totalTime = 0;
            state.isPlaying = false;
        },
        setPlayMode(state, mode) {
            state.playMode = mode;
            this.commit('saveState');
        },
        setPlaylist(state, playlist) {
            const formattedPlaylist = (playlist || []).map(song => formatSongForPlaylist(song));
            state.playlist = deduplicatePlaylist(formattedPlaylist);
            this.commit('saveState');
        },
        removeSongFromPlaylist(state, songId) {
            const newPlaylist = removeSongFromPlaylist(state.playlist, songId);
            state.playlist = newPlaylist;
            if (state.currentSong && String(state.currentSong.id) === String(songId)) {
                if (newPlaylist.length > 0) {
                    this.commit('setCurrentSong', newPlaylist[0]);
                } else {
                    this.commit('setCurrentSong', null);
                }
            }
            this.commit('saveState');
        },
        addToPlaylist(state, song) {
            state.playlist = addSongToPlaylist(state.playlist, song, false);
            this.commit('saveState');
        },
        addAndPlaySong(state, song) {
            state.playlist = addSongToPlaylist(state.playlist, song, true);
            state.currentSong = formatSongForPlaylist({ ...song, isCurrent: true });
            this.commit('saveState');
        },
        removeFromPlaylist(state, songId) {
            state.playlist = removeSongFromPlaylist(state.playlist, songId);
            this.commit('saveState');
        },
        clearPlaylist(state) {
            state.playlist = [];
            this.commit('saveState');
        },
        playNextSong(state) {
            const nextSong = getNextSong(state.playlist, state.currentSong, state.playMode);
            if (nextSong) {
                state.currentSong = formatSongForPlaylist({ ...nextSong, isCurrent: true });
                state.playlist = state.playlist.map(song => ({
                    ...song,
                    isCurrent: isSongEqual(song, nextSong)
                }));
                this.commit('saveState');
            }
        },
        playPrevSong(state) {
            const prevSong = getPrevSong(state.playlist, state.currentSong, state.playMode);
            if (prevSong) {
                state.currentSong = formatSongForPlaylist({ ...prevSong, isCurrent: true });
                state.playlist = state.playlist.map(song => ({
                    ...song,
                    isCurrent: isSongEqual(song, prevSong)
                }));
                this.commit('saveState');
            }
        },
        updateSongLikeStatus(state, { songId, isLiked }) {
            if (state.currentSong && String(state.currentSong.id) === String(songId)) {
                state.currentSong.isLiked = isLiked;
            }
            if (state.playlist && state.playlist.length > 0) {
                state.playlist = state.playlist.map(song => {
                    if (String(song.id) === String(songId)) {
                        return { ...song, isLiked };
                    }
                    return song;
                });
            }
            this.commit('saveState');
        },
        batchUpdateLikeStatus(state, likedSongIds) {
            if (!likedSongIds || !Array.isArray(likedSongIds)) return;
            if (state.playlist && state.playlist.length > 0) {
                state.playlist = state.playlist.map(song => ({
                    ...song,
                    isLiked: likedSongIds.includes(String(song.id))
                }));
            }
            if (state.currentSong) {
                const isCurrentSongLiked = likedSongIds.includes(String(state.currentSong.id));
                state.currentSong.isLiked = isCurrentSongLiked;
            }
            this.commit('saveState');
        },
        saveState(state) {
            const stateToSave = {
                currentSong: state.currentSong,
                isPlaying: state.isPlaying,
                sidebarExpanded: state.sidebarExpanded,
                currentTime: state.currentTime,
                totalTime: state.totalTime,
                volume: state.volume,
                isMuted: state.isMuted,
                playMode: state.playMode,
                playlist: state.playlist
            };
            localStorage.setItem('musicPlayerState', JSON.stringify(stateToSave));
        },

        // 用户状态相关
        setCurrentUser(state, user) {
            const avatarUrl = user.avatarUrl || user.avatar;
            state.currentUser = {
                id: user.id,
                username: user.username,
                email: user.email,
                name: user.name,
                userType: user.userType,
                loginTime: user.loginTime,
                avatar: avatarUrl,
                avatarUrl: avatarUrl // 新增：同时设置 avatarUrl 字段
            };
            this.commit('saveUserState');
        },
        setCurrentUserType(state, userType) {
            state.currentUserType = userType;
            this.commit('saveUserState');
        },
        setUserLoginTime(state, loginTime) {
            state.userLoginTime = loginTime;
            this.commit('saveUserState');
        },
        logoutUser(state) {
            state.currentUser = null;
            state.currentUserType = null;
            state.userLoginTime = null;
            this.commit('saveUserState');
        },
        saveUserState(state) {
            const userStateToSave = {
                currentUser: state.currentUser,
                currentUserType: state.currentUserType,
                userLoginTime: state.userLoginTime
            };
            localStorage.setItem('userState', JSON.stringify(userStateToSave));
        },

        // 聊天相关
        setChatConversations(state, conversations) {
            state.chatConversations = conversations;
        },
        addChatConversation(state, conversation) {
            const existingIndex = state.chatConversations.findIndex(c => c.id === conversation.id);
            if (existingIndex === -1) {
                state.chatConversations.unshift(conversation);
            } else {
                state.chatConversations.splice(existingIndex, 1, conversation);
                state.chatConversations.unshift(state.chatConversations.splice(existingIndex, 1)[0]);
            }
        },
        setTargetChatUser(state, user) {
            state.targetChatUser = user;
        },
        clearTargetChatUser(state) {
            state.targetChatUser = null;
        },

        // 通知相关
        SET_NOTIFICATIONS(state, notifications) {
            state.notifications = notifications;
            this.commit('saveNotificationsState');
        },
        addNotification(state, notification) {
            const newNotification = {
                id: notification.id || Date.now() + Math.floor(Math.random() * 1000),
                type: notification.type || 'system',
                title: notification.title || '新通知',
                content: notification.content || '',
                timestamp: notification.timestamp || new Date().toISOString(),
                isRead: notification.isRead || false,
                relatedId: notification.relatedId,
                relatedPath: notification.relatedPath
            };
            const exists = state.notifications.some(n => n.id === newNotification.id);
            if (!exists) {
                state.notifications.unshift(newNotification);
                this.commit('saveNotificationsState');
            }
        },
        markNotificationAsRead(state, notificationId) {
            const notification = state.notifications.find(n => n.id === notificationId);
            if (notification) {
                notification.isRead = true;
                this.commit('saveNotificationsState');
            }
        },
        markAllNotificationsAsRead(state) {
            state.notifications.forEach(notification => {
                notification.isRead = true;
            });
            this.commit('saveNotificationsState');
        },
        deleteNotification(state, notificationId) {
            state.notifications = state.notifications.filter(n => n.id !== notificationId);
            this.commit('saveNotificationsState');
        },
        clearAllNotifications(state) {
            state.notifications = [];
            this.commit('saveNotificationsState');
        },
        saveNotificationsState(state) {
            const notificationsStateToSave = {
                notifications: state.notifications
            };
            localStorage.setItem('notificationsState', JSON.stringify(notificationsStateToSave));
        },
        SET_WS_CONNECTED(state, status) {
            state.wsConnected = status;
        },
        setDeliveryMethods(state, methods) {
            state.deliveryMethods = methods;
        }
    },

    actions: {
        // 用户登录（不再需要 isPlatform 参数）
        userLogin({ commit }, { userData, userType }) {
            const avatarUrl = userData.avatarUrl || userData.avatar || null;
            const user = {
                id: userData.id || Date.now(),
                username: userData.username,
                email: userData.email || userData.account,
                name: userData.name || userData.username,
                userType: userType,
                loginTime: new Date().toISOString(),
                avatar: avatarUrl,
                avatarUrl: avatarUrl // 新增：同时设置 avatarUrl 字段
            };
            commit('setCurrentUser', user);
            commit('setCurrentUserType', userType);
            commit('setUserLoginTime', user.loginTime);
            return Promise.resolve(user);
        },
        userLogout({ commit }) {
            commit('logoutUser');
            return Promise.resolve();
        },

        // 播放歌曲
        async playSong({ commit, state, dispatch }, song) {
            console.log('Vuex playSong action called with song:', song);
            if (state.audio) {
                const audio = state.audio;
                audio.pause();
                audio.src = '';
                audio.removeAttribute('src');
                audio.load();
                commit('setAudio', null);
            }
            commit('resetAudioState');
            // 兼容多种音频URL字段名
            const audioSrc = song.audioUrl || song.audioSrc || song.audio || song.songAudioUrl;
            if (!audioSrc) {
                console.error('No audio source provided for song:', song);
                throw new Error('该歌曲暂无音频文件');
            }
            if (audioSrc.includes('http://localhost:8000') && audioSrc.includes('check-music')) {
                console.error('Invalid audio source URL:', audioSrc);
                throw new Error('音频文件路径错误');
            }
            console.log('Creating new audio instance with src:', audioSrc);
            const audio = new Audio(audioSrc);
            audio.volume = state.volume / 100;
            audio.muted = state.isMuted;
            audio.preload = 'metadata';

            const onTimeUpdate = () => {
                commit('setCurrentTime', audio.currentTime);
            };
            const onLoadedMetadata = () => {
                console.log('Audio metadata loaded, duration:', audio.duration);
                commit('setTotalTime', audio.duration);
                // 更新当前歌曲的totalTime字段，确保所有地方使用一致的时长
                if (state.currentSong) {
                    const updatedSong = {
                        ...state.currentSong,
                        totalTime: audio.duration
                    };
                    commit('setCurrentSong', updatedSong);
                }
            };
            const onEnded = () => {
                console.log('Audio ended');
                commit('setIsPlaying', false);
                commit('setCurrentTime', 0);
                if (state.playMode === 'loop') {
                    audio.currentTime = 0;
                    audio.play().then(() => {
                        commit('setIsPlaying', true);
                    });
                } else {
                    commit('playNextSong');
                    if (state.currentSong && state.currentSong.audioUrl) {
                        audio.src = state.currentSong.audioUrl;
                        audio.load();
                        audio.play().then(() => {
                            commit('setIsPlaying', true);
                        });
                    }
                }
            };
            const onError = (e) => {
                console.error('Audio error:', e);
                commit('setIsPlaying', false);
            };
            const onCanPlay = () => {
                console.log('Audio can play');
            };

            audio.addEventListener('timeupdate', onTimeUpdate);
            audio.addEventListener('loadedmetadata', onLoadedMetadata);
            audio.addEventListener('ended', onEnded);
            audio.addEventListener('error', onError);
            audio.addEventListener('canplay', onCanPlay);

            commit('setAudio', audio);

            // 使用formatSongForPlaylist统一处理歌曲数据，包括时长
            const formattedSong = formatSongForPlaylist(song);
            commit('addAndPlaySong', formattedSong);
            await dispatch('checkAndUpdateLikeStatus', song.id);

            // 记录播放历史
            const userData = localStorage.getItem('user');
            let currentUserId = null;
            if (userData) {
                try {
                    const user = JSON.parse(userData);
                    currentUserId = user.id || user.userId;
                } catch (e) {
                    console.error('解析用户数据失败:', e);
                }
            }
            if (currentUserId && song.id) {
                try {
                    await this._vm.$axios.post('/api/music/play', null, {
                        params: {
                            userId: currentUserId,
                            songId: song.id
                        }
                    });
                    console.log('Vuex: 播放历史记录成功');
                } catch (error) {
                    console.error('Vuex: 记录播放历史失败:', error);
                    // 记录失败不影响播放
                }
            }

            try {
                audio.load();
                const playPromise = audio.play();
                if (playPromise !== undefined) {
                    await playPromise;
                    console.log('Audio playback started successfully');
                    commit('setIsPlaying', true);
                }
            } catch (error) {
                console.error('Audio play failed:', error);
                commit('setIsPlaying', false);
                if (error.name === 'NotAllowedError') {
                    throw new Error('浏览器自动播放策略限制，请手动点击播放按钮');
                } else if (error.name === 'AbortError') {
                    console.log('忽略AbortError，这是快速切换歌曲时的正常行为');
                } else if (error.message && error.message.includes('interrupted by a call to pause()')) {
                    console.log('忽略play()被pause()中断的错误，这是快速切换歌曲时的正常行为');
                } else {
                    throw error;
                }
            }
        },

        async checkAndUpdateLikeStatus({ commit }, songId) {
            const userData = localStorage.getItem('user');
            let currentUserId = null;
            if (userData) {
                try {
                    const user = JSON.parse(userData);
                    currentUserId = user.id || user.userId;
                } catch (e) {
                    console.error('解析用户数据失败:', e);
                    return;
                }
            }
            if (!currentUserId) return;
            try {
                const response = await this._vm.$axios.get(`/music/liked`, {
                    params: { userId: currentUserId }
                });
                if (response.data.success && response.data.data) {
                    const likedSongs = response.data.data;
                    const isSongLiked = likedSongs.some(song =>
                        String(song.id) === String(songId) || String(song.songId) === String(songId)
                    );
                    commit('updateSongLikeStatus', { songId, isLiked: isSongLiked });
                }
            } catch (error) {
                console.error('检查喜欢状态失败:', error);
            }
        },

        async batchCheckLikeStatus({ commit }) {
            const userData = localStorage.getItem('user');
            let currentUserId = null;
            if (userData) {
                try {
                    const user = JSON.parse(userData);
                    currentUserId = user.id || user.userId;
                } catch (e) {
                    console.error('解析用户数据失败:', e);
                    return;
                }
            }
            if (!currentUserId) return;
            try {
                const response = await this._vm.$axios.get(`/music/liked`, {
                    params: { userId: currentUserId }
                });
                if (response.data.success && response.data.data) {
                    const likedSongs = response.data.data;
                    const likedSongIds = likedSongs.map(song => String(song.id || song.songId));
                    commit('batchUpdateLikeStatus', likedSongIds);
                }
            } catch (error) {
                console.error('批量检查喜欢状态失败:', error);
            }
        },

        async togglePlay({ commit, state }) {
            const { isPlaying, audio } = state;
            if (isPlaying) {
                audio && audio.pause();
                commit('setIsPlaying', false);
            } else {
                if (!state.currentSong || !state.currentSong.audioUrl) {
                    throw new Error('当前没有可播放的歌曲');
                }
                try {
                    if (audio && audio.src) {
                        await audio.play();
                        commit('setIsPlaying', true);
                    } else {
                        await this.dispatch('playSong', state.currentSong);
                    }
                } catch (error) {
                    console.error('Toggle play failed:', error);
                    throw error;
                }
            }
        },

        async nextSong({ state, dispatch }) {
            const nextSong = getNextSong(state.playlist, state.currentSong, state.playMode);
            if (nextSong) {
                await dispatch('playSong', nextSong);
            }
        },

        async prevSong({ state, dispatch }) {
            const prevSong = getPrevSong(state.playlist, state.currentSong, state.playMode);
            if (prevSong) {
                await dispatch('playSong', prevSong);
            }
        },

        togglePlayMode({ commit, state }) {
            const modes = ['sequence', 'random', 'loop'];
            const currentIndex = modes.indexOf(state.playMode);
            const nextMode = modes[(currentIndex + 1) % modes.length];
            commit('setPlayMode', nextMode);
            return nextMode;
        },

        async updateLikeStatus({ commit, dispatch }, { songId, isLiked, userId }) {
            try {
                const response = await this._vm.$axios.post(`/music/like`, {
                    userId,
                    songId,
                    liked: isLiked
                });
                if (response.data.success) {
                    commit('updateSongLikeStatus', { songId, isLiked });
                    await dispatch('batchCheckLikeStatus');
                    return { success: true, liked: isLiked };
                } else {
                    return { success: false, message: response.data.message };
                }
            } catch (error) {
                console.error('更新喜欢状态失败:', error);
                return { success: false, message: error.message };
            }
        },

        // 聊天相关
        setTargetChatUser({ commit }, user) {
            commit('setTargetChatUser', user);
        },
        clearTargetChatUser({ commit }) {
            commit('clearTargetChatUser');
        },
        async loadChatConversations({ commit }, userId) {
            try {
                if (!userId) return [];
                const response = await this._vm.$axios.get('/api/chat/conversations', {
                    params: { userId }
                });
                if (response.data.success) {
                    commit('setChatConversations', response.data.conversations || []);
                    return response.data.conversations || [];
                }
            } catch (error) {
                console.error('加载对话列表失败:', error);
            }
            return [];
        },
        createChatConversation({ commit }, { user1Id, user2Id }) {
            if (!user1Id || !user2Id) return null;
            const newConversation = {
                id: Date.now(),
                user1Id: Math.min(user1Id, user2Id),
                user2Id: Math.max(user1Id, user2Id),
                lastMessage: '暂无消息',
                lastMessageTime: new Date().toISOString(),
                lastMessageType: 'TEXT',
                unreadCount: 0
            };
            commit('addChatConversation', newConversation);
            return newConversation;
        },

        // 通知相关
        loadNotifications({ commit }) {
            try {
                const saved = localStorage.getItem('notificationsState');
                if (saved) {
                    const parsed = JSON.parse(saved);
                    if (parsed.notifications) {
                        commit('SET_NOTIFICATIONS', parsed.notifications);
                    }
                }
            } catch (e) {
                console.error('加载通知失败', e);
            }
        },
        addTestNotification({ commit }, type = 'system') {
            const testNotifications = {
                interaction: {
                    title: '收到新的点赞',
                    content: '用户 "音乐爱好者" 点赞了你的动态',
                    type: 'interaction',
                    relatedPath: '/profile/likes'
                },
                transaction: {
                    title: '订单支付成功',
                    content: '你的订单 #123456 已支付成功',
                    type: 'transaction',
                    relatedPath: '/orders/123456'
                },
                system: {
                    title: '系统通知',
                    content: 'SoundScape 已更新至最新版本，新增了多项功能',
                    type: 'system',
                    relatedPath: '/updates'
                }
            };
            const notification = testNotifications[type] || testNotifications.system;
            notification.id = Date.now() + Math.floor(Math.random() * 1000);
            notification.timestamp = new Date().toISOString();
            notification.isRead = false;
            commit('addNotification', notification);
        },
        handleIncomingNotification({ commit }, notification) {
            commit('addNotification', notification);
        },
        initWebSocket({ commit, state }) {
            console.log('WebSocket 初始化占位，当前用户:', state.currentUser);
            commit('SET_WS_CONNECTED', true);
        },
        disconnectWebSocket({ commit }) {
            commit('SET_WS_CONNECTED', false);
        },

        // 发货方式
        async fetchDeliveryMethods({ commit }, userId) {
            try {
                const response = await this._vm.$axios.get('/api/shop/delivery-methods', {
                    params: { userId }
                });
                if (response.data.success && response.data.deliveryMethods) {
                    commit('setDeliveryMethods', response.data.deliveryMethods);
                    return response.data.deliveryMethods;
                }
            } catch (error) {
                console.error('获取发货方式失败:', error);
            }
            return [];
        },
        async saveDeliveryMethods({ commit }, { userId, deliveryMethods }) {
            try {
                const response = await this._vm.$axios.put('/api/shop/delivery-methods', {
                    userId,
                    deliveryMethods
                });
                if (response.data.success) {
                    commit('setDeliveryMethods', deliveryMethods);
                    return true;
                }
            } catch (error) {
                console.error('保存发货方式失败:', error);
            }
            return false;
        }
    }
});