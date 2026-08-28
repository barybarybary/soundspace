/**
 * 播放列表工具函数
 */
import { formatSongForPlaylist, isSongEqual } from './songUtils';

/**
 * 添加歌曲到播放列表（防重复）
 */
export const addSongToPlaylist = (playlist, song, markAsCurrent = false) => {
    const formattedSong = formatSongForPlaylist({
        ...song,
        isCurrent: markAsCurrent
    });

    // 检查是否已存在
    const existingIndex = playlist.findIndex(item => isSongEqual(item, formattedSong));

    if (existingIndex === -1) {
        // 新歌曲：添加到列表
        const newPlaylist = [...playlist, formattedSong];

        // 如果标记为当前，需要确保其他歌曲的isCurrent为false
        if (markAsCurrent) {
            return newPlaylist.map(s => ({
                ...s,
                isCurrent: isSongEqual(s, formattedSong)
            }));
        }

        return newPlaylist;
    } else {
        // 已存在：更新当前歌曲状态
        const updatedPlaylist = [...playlist];
        updatedPlaylist[existingIndex] = {
            ...updatedPlaylist[existingIndex],
            ...formattedSong,
            isCurrent: markAsCurrent ? true : updatedPlaylist[existingIndex].isCurrent
        };

        // 如果标记为当前，需要确保其他歌曲的isCurrent为false
        if (markAsCurrent) {
            return updatedPlaylist.map((s, index) => ({
                ...s,
                isCurrent: index === existingIndex
            }));
        }

        return updatedPlaylist;
    }
};

/**
 * 批量添加歌曲到播放列表
 */
export const addSongsToPlaylist = (playlist, songs) => {
    let newPlaylist = [...playlist];

    songs.forEach(song => {
        newPlaylist = addSongToPlaylist(newPlaylist, song);
    });

    return newPlaylist;
};

/**
 * 从播放列表移除歌曲
 */
export const removeSongFromPlaylist = (playlist, songId) => {
    return playlist.filter(song => String(song.id) !== String(songId));
};

/**
 * 清理播放列表中的重复歌曲
 */
export const deduplicatePlaylist = (playlist) => {
    const uniqueSongs = [];
    const seenIds = new Set();
    const seenKeys = new Set();

    playlist.forEach(song => {
        const idKey = String(song.id);
        const contentKey = `${song.name}|${song.artist}|${song.audioUrl}`;

        // 检查是否重复
        if (!seenIds.has(idKey) && !seenKeys.has(contentKey)) {
            seenIds.add(idKey);
            seenKeys.add(contentKey);
            uniqueSongs.push(song);
        }
    });

    return uniqueSongs;
};

/**
 * 限制播放列表长度
 */
export const limitPlaylistLength = (playlist, maxLength = 50) => {
    return playlist.length > maxLength ? playlist.slice(0, maxLength) : playlist;
};

/**
 * 获取下一首歌曲
 */
export const getNextSong = (playlist, currentSong, mode = 'sequence') => {
    if (!playlist || playlist.length === 0) return null;
    if (!currentSong) return playlist[0];

    const currentIndex = playlist.findIndex(song => isSongEqual(song, currentSong));

    switch (mode) {
        case 'random': {
            const randomIndex = Math.floor(Math.random() * playlist.length);
            return playlist[randomIndex];
        }

        case 'loop':
            // 单曲循环，返回当前歌曲
            return currentSong;

        case 'sequence':
        default: {
            const nextIndex = (currentIndex + 1) % playlist.length;
            return playlist[nextIndex];
        }
    }
};

/**
 * 获取上一首歌曲
 */
export const getPrevSong = (playlist, currentSong, mode = 'sequence') => {
    if (!playlist || playlist.length === 0) return null;
    if (!currentSong) return playlist[playlist.length - 1];

    const currentIndex = playlist.findIndex(song => isSongEqual(song, currentSong));

    switch (mode) {
        case 'random': {
            const randomIndex = Math.floor(Math.random() * playlist.length);
            return playlist[randomIndex];
        }

        case 'loop':
            // 单曲循环，返回当前歌曲
            return currentSong;

        case 'sequence':
        default: {
            const prevIndex = (currentIndex - 1 + playlist.length) % playlist.length;
            return playlist[prevIndex];
        }
    }
};