/**
 * 歌曲工具函数 - 统一处理歌曲相关的格式化、验证等逻辑
 */

/**
 * 统一的时长格式化函数 - 增强版
 */
export const formatDuration = (durationValue) => {
    // 如果已经是 null 或 undefined，返回默认值
    if (durationValue == null) {
        console.log('formatDuration: durationValue 为 null/undefined，返回 0:00');
        return '0:00';
    }

    // 如果是字符串类型
    if (typeof durationValue === 'string') {
        // 检查是否为特殊字符串
        if (durationValue === '0.00' || durationValue === '0.0' ||
            durationValue.toLowerCase() === 'nannan' ||
            durationValue.toLowerCase() === 'nan' ||
            durationValue.trim() === '') {
            return '0:00';
        }

        // 检查是否已经是格式化的字符串
        if (durationValue.includes(':')) {
            const parts = durationValue.split(':');
            if (parts.length === 2) {
                const mins = parseInt(parts[0]);
                const secs = parseInt(parts[1]);
                if (!isNaN(mins) && !isNaN(secs) && mins >= 0 && secs >= 0) {
                    // 计算总秒数
                    const totalSeconds = mins * 60 + secs;
                    // 检查总秒数是否合理（不超过1小时）
                    if (totalSeconds > 3600) {
                        // 如果超过1小时，限制为59:59
                        return '59:59';
                    }
                    // 确保秒数不超过59
                    const validSecs = Math.min(secs, 59);
                    return `${mins}:${validSecs.toString().padStart(2, '0')}`;
                }
            }
        }

        // 尝试将字符串转换为数字
        const numValue = Number(durationValue);
        if (!isNaN(numValue) && numValue >= 0 && isFinite(numValue)) {
            durationValue = numValue;
        } else {
            return '0:00';
        }
    }

    // 如果是数字类型
    if (typeof durationValue === 'number') {
        if (durationValue <= 0) {
            return '0:00';
        }

        // 处理异常大的数值
        if (durationValue > 86400) {
            durationValue = Math.floor(durationValue / 1000);
        }

        if (durationValue > 3600) {
            durationValue = 3599;
        }

        const mins = Math.floor(durationValue / 60);
        const secs = Math.floor(durationValue % 60);
        return `${mins}:${secs.toString().padStart(2, '0')}`;
    }

    return '0:00';
};

/**
 * 统一的时长清洗函数 - 增强版
 */
export const cleanDurationData = (duration) => {
    // 如果已经是数字，直接返回
    if (typeof duration === 'number') {
        if (duration <= 0) return 180;
        if (duration > 86400) return Math.floor(duration / 1000);
        return duration;
    }

    // 如果是字符串
    if (typeof duration === 'string') {
        // 处理特殊字符串
        if (duration === '0.00' || duration === '0.0' ||
            duration.toLowerCase() === 'nannan' ||
            duration.toLowerCase() === 'nan' ||
            duration.trim() === '' ||
            duration === 'null' ||
            duration === 'undefined') {
            return 180;
        }

        // 如果已经是格式化字符串
        if (duration.includes(':')) {
            const parts = duration.split(':');
            if (parts.length === 2) {
                const mins = parseInt(parts[0]) || 0;
                const secs = parseInt(parts[1]) || 0;
                const totalSeconds = mins * 60 + secs;
                // 检查总秒数是否合理（不超过1小时）
                if (totalSeconds > 3600) {
                    // 如果超过1小时，限制为3599秒
                    return 3599;
                }
                return totalSeconds > 0 ? totalSeconds : 180;
            }
        }

        // 尝试转换为数字
        const numValue = Number(duration);
        if (!isNaN(numValue) && numValue >= 0) {
            if (numValue <= 0) return 180;
            if (numValue > 86400) return Math.floor(numValue / 1000);
            return numValue;
        }
    }

    // 默认值
    return 180;
};

/**
 * 统一的歌曲格式化函数
 */
export const formatSongForPlaylist = (song) => {
    if (!song) return null;

    // 清洗时长数据
    const cleanedDuration = cleanDurationData(song.duration);

    // 创建格式化后的歌曲对象，先扩展原始song对象，再覆盖需要格式化的字段
    return {
        // 先保留原始字段
        ...song,
        id: song.id || Date.now(),
        name: song.name || song.songName || '未知歌曲',
        artist: song.artist || '未知歌手',
        album: song.album || '',
        cover: song.cover || song.coverUrl || 'https://picsum.photos/300/300?random=20',
        duration: formatDuration(cleanedDuration),
        originalDuration: cleanedDuration,
        // 同时设置totalTime字段以兼容播放器组件的期望
        totalTime: cleanedDuration,
        audioUrl: song.audioUrl || song.audioSrc || song.audio || song.songAudioUrl,
        isCurrent: song.isCurrent || false
    };
};

/**
 * 统一的歌曲相等判断
 */
export const isSongEqual = (song1, song2) => {
    if (!song1 || !song2) return false;

    // 精确ID匹配
    if (song1.id && song2.id && String(song1.id) === String(song2.id)) return true;

    // 组合条件匹配
    return song1.name === song2.name &&
        song1.artist === song2.artist &&
        song1.audioUrl === song2.audioUrl;
};

/**
 * 检查歌曲是否在播放列表中
 */
export const isSongInPlaylist = (playlist, song) => {
    return playlist.some(item => isSongEqual(item, song));
};

/**
 * 更新播放列表中的当前播放状态
 */
export const updateCurrentSongInPlaylist = (playlist, currentSong) => {
    return playlist.map(song => ({
        ...song,
        isCurrent: isSongEqual(song, currentSong)
    }));
};

/**
 * 获取默认歌曲封面URL
 */
export const getDefaultCoverUrl = (artist) => {
    if (!artist || artist.trim() === '') {
        return 'https://picsum.photos/60/60?random=default';
    }

    const hash = Math.abs(artist.hashCode ? artist.hashCode() :
        artist.split('').reduce((acc, char) => acc + char.charCodeAt(0), 0));
    const randomId = hash % 100 + 11;
    return `https://picsum.photos/60/60?random=${randomId}`;
};