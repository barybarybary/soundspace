<template>
  <div class="music-upload-container">
    <!-- 页面头部 -->
    <div class="page-header">
      <div class="header-left">
        <h1 class="page-title">🎵 音乐上传中心</h1>
        <p class="page-subtitle">分享你的音乐作品，与世界共鸣</p>
      </div>
    </div>

    <!-- 创作流程步骤 -->
    <div class="creation-steps">
      <el-steps :active="currentStep" finish-status="success" align-center>
        <el-step title="上传文件" description="选择音频和封面">
          <template #icon>
            <div class="step-icon" :class="{ active: currentStep >= 1 }">
              <i class="el-icon-upload"></i>
            </div>
          </template>
        </el-step>
        <el-step title="填写信息" description="完善歌曲详情">
          <template #icon>
            <div class="step-icon" :class="{ active: currentStep >= 2 }">
              <i class="el-icon-edit"></i>
            </div>
          </template>
        </el-step>
        <el-step title="发布设置" description="配置版权和分发">
          <template #icon>
            <div class="step-icon" :class="{ active: currentStep >= 3 }">
              <i class="el-icon-setting"></i>
            </div>
          </template>
        </el-step>
      </el-steps>
    </div>

    <!-- 步骤1：上传文件 -->
    <div v-show="currentStep === 1" class="step-container">
      <div class="step-card glass-effect">
        <div class="step-header">
          <div class="step-indicator">
            <span class="step-number">01</span>
            <h3 class="step-title">上传音乐文件</h3>
          </div>
          <p class="step-description">上传你的音频文件和封面图片</p>
        </div>

        <div class="upload-grid">
          <!-- 音频上传区域 -->
          <div class="upload-card audio-upload">
            <div class="upload-header">
              <div class="upload-icon-wrapper">
                <i class="el-icon-microphone"></i>
              </div>
              <div class="upload-title">
                <h4>上传音频</h4>
                <p>支持 MP3, WAV, FLAC 格式，最大 50MB</p>
              </div>
            </div>
            
            <div 
              class="upload-area"
              :class="{ 'dragging': isAudioDragging, 'has-file': songData.audioFile }"
              @dragover.prevent="handleAudioDragOver"
              @dragleave.prevent="isAudioDragging = false"
              @drop.prevent="handleAudioDrop"
            >
              <div v-if="!songData.audioFile" class="upload-placeholder">
                <div class="upload-icon">
                  <i class="el-icon-upload"></i>
                </div>
                <h4>拖放音频文件到这里</h4>
                <el-button 
                  type="primary" 
                  size="medium"
                  @click="selectAudioFile"
                  class="select-btn"
                >
                  <i class="el-icon-folder-opened"></i> 选择文件
                </el-button>
                <input 
                  type="file" 
                  ref="audioInput" 
                  accept="audio/*" 
                  @change="handleAudioFileSelect"
                  hidden
                >
              </div>
              
              <div v-else class="file-preview">
                <div class="file-info">
                  <div class="file-icon audio">
                    <i class="el-icon-headset"></i>
                  </div>
                  <div class="file-details">
                    <h5>{{ songData.audioFile.name }}</h5>
                    <div class="file-meta">
                      <span><i class="el-icon-document"></i> {{ formatFileSize(songData.audioFile.size) }}</span>
                      <span><i class="el-icon-time"></i> {{ formatDuration(songData.duration || estimateDuration(songData.audioFile)) }}</span>
                      <span><i class="el-icon-mic"></i> {{ getAudioQuality(songData.audioFile) }}</span>
                    </div>
                  </div>
                  <el-button 
                    type="text" 
                    icon="el-icon-close"
                    @click="removeAudioFile"
                    class="remove-btn"
                  ></el-button>
                </div>
                
                <!-- 音频波形预览 -->
                <div class="waveform-preview">
                  <div class="waveform-visual">
                    <div v-for="i in 40" :key="i" 
                      class="wave-bar" 
                      :style="{ height: getRandomHeight() + 'px' }"
                    ></div>
                  </div>
                </div>
                
                <!-- 音频播放器 -->
                <div v-if="audioPreviewUrl" class="audio-player-container">
                  <audio 
                    controls 
                    :src="audioPreviewUrl" 
                    class="audio-player"
                    @loadedmetadata="handleAudioLoaded"
                  ></audio>
                </div>
              </div>
            </div>
          </div>

          <!-- 封面上传区域 -->
          <div class="upload-card cover-upload">
            <div class="upload-header">
              <div class="upload-icon-wrapper">
                <i class="el-icon-picture"></i>
              </div>
              <div class="upload-title">
                <h4>上传封面</h4>
                <p>支持 JPG, PNG 格式，建议尺寸 1000×1000px</p>
              </div>
            </div>
            
            <div 
              class="upload-area cover-area"
              :class="{ 'dragging': isCoverDragging, 'has-file': songData.coverFile }"
              @dragover.prevent="handleCoverDragOver"
              @dragleave.prevent="isCoverDragging = false"
              @drop.prevent="handleCoverDrop"
            >
              <div v-if="!songData.coverFile" class="upload-placeholder">
                <div class="upload-icon">
                  <i class="el-icon-picture-outline"></i>
                </div>
                <h4>拖放封面图片到这里</h4>
                <el-button 
                  type="primary" 
                  size="medium"
                  @click="selectCoverFile"
                  class="select-btn"
                >
                  <i class="el-icon-folder-opened"></i> 选择图片
                </el-button>
                <input 
                  type="file" 
                  ref="coverInput" 
                  accept="image/*" 
                  @change="handleCoverFileSelect"
                  hidden
                >
              </div>
              
              <div v-else class="cover-preview-container">
                <div class="cover-image-wrapper">
                  <img 
                    :src="coverPreviewUrl" 
                    alt="封面预览" 
                    class="cover-image"
                  >
                  <div class="cover-overlay">
                    <el-button 
                      type="primary" 
                      size="small"
                      icon="el-icon-refresh"
                      @click="selectCoverFile"
                    >
                      更换图片
                    </el-button>
                    <el-button 
                      type="text" 
                      icon="el-icon-close"
                      @click="removeCoverFile"
                      class="cover-remove-btn"
                    ></el-button>
                  </div>
                </div>
                
                <div class="cover-info">
                  <p><i class="el-icon-picture"></i> {{ songData.coverFile.name }}</p>
                  <p><i class="el-icon-document"></i> {{ formatFileSize(songData.coverFile.size) }}</p>
                </div>
              </div>
            </div>
          </div>
        </div>

        <div class="step-actions">
          <el-button @click="cancelUpload">取消</el-button>
          <el-button 
            type="primary" 
            @click="goToNextStep"
            :disabled="!canProceedToStep2"
            class="next-btn"
          >
            下一步：填写信息 <i class="el-icon-arrow-right"></i>
          </el-button>
        </div>
      </div>
    </div>

    <!-- 步骤2：填写信息 -->
    <div v-show="currentStep === 2" class="step-container">
      <div class="step-card glass-effect">
        <div class="step-header">
          <div class="step-indicator">
            <span class="step-number">02</span>
            <h3 class="step-title">填写歌曲信息</h3>
          </div>
          <p class="step-description">完善歌曲信息，让听众更好地了解你的作品</p>
        </div>

        <div class="form-grid">
          <!-- 基本信息卡片 -->
          <div class="form-card basic-info">
            <div class="card-header">
              <div class="card-icon">
                <i class="el-icon-info"></i>
              </div>
              <div class="card-title">
                <h4>基本信息</h4>
                <p>填写歌曲的基本信息</p>
              </div>
            </div>
            
            <el-form 
              ref="songForm"
              :model="songData"
              :rules="formRules"
              label-position="top"
              class="song-form"
            >
              <div class="form-row">
                <el-form-item label="歌曲标题" prop="title" class="form-item-full">
                  <el-input 
                    v-model="songData.title" 
                    placeholder="请输入歌曲标题"
                    size="large"
                    class="form-input"
                  >
                    <template #prefix>
                      <i class="el-icon-edit"></i>
                    </template>
                  </el-input>
                </el-form-item>
              </div>
              
              <div class="form-row">
                <el-form-item label="歌手/乐队" prop="artist" class="form-item-half">
                  <el-input 
                    v-model="songData.artist" 
                    placeholder="请输入歌手或乐队名称"
                    class="form-input"
                  >
                    <template #prefix>
                      <i class="el-icon-user"></i>
                    </template>
                  </el-input>
                </el-form-item>
                
                <el-form-item label="专辑名称" class="form-item-half">
                  <el-input 
                    v-model="songData.album" 
                    placeholder="请输入专辑名称（可选）"
                    class="form-input"
                  >
                    <template #prefix>
                      <i class="el-icon-disc"></i>
                    </template>
                  </el-input>
                </el-form-item>
              </div>
              
              <div class="form-row">
                <el-form-item label="发行年份" class="form-item-full">
                  <el-date-picker
                    v-model="songData.releaseYear"
                    type="year"
                    placeholder="选择发行年份"
                    format="yyyy"
                    value-format="yyyy"
                    class="form-input"
                  />
                </el-form-item>
              </div>
            </el-form>
          </div>

          <!-- 高级设置卡片 -->
          <div class="form-card advanced-settings">
            <div class="card-header">
              <div class="card-icon">
                <i class="el-icon-setting"></i>
              </div>
              <div class="card-title">
                <h4>高级设置</h4>
                <p>配置歌曲的高级选项</p>
              </div>
            </div>
            
            <div class="settings-list">
              <div class="setting-item">
                <div class="setting-header">
                  <span class="setting-label">下载权限</span>
                  <el-switch
                    v-model="songData.downloadable"
                    active-text=""
                    inactive-text=""
                  ></el-switch>
                </div>
                <p class="setting-hint">{{ songData.downloadable ? '允许下载' : '禁止下载' }} - 允许用户下载此音乐文件</p>
              </div>
              

            </div>

            <!-- 上传进度 -->
            <div v-if="uploadProgress > 0" class="upload-progress-container">
              <div class="progress-header">
                <span>上传进度</span>
                <span>{{ uploadProgress }}%</span>
              </div>
              <el-progress 
                :percentage="uploadProgress" 
                :stroke-width="6"
                :color="uploadProgressColor"
                :show-text="false"
              />
              <div class="progress-stats">
                <span>已上传: {{ formatFileSize(uploadedBytes) }}</span>
                <span>剩余时间: {{ calculateRemainingTime() }}</span>
              </div>
            </div>
          </div>
        </div>

        <div class="step-actions">
          <el-button @click="goToPreviousStep">
            <i class="el-icon-arrow-left"></i> 上一步
          </el-button>
          <el-button 
            type="primary" 
            @click="goToNextStep"
            :loading="isSaving"
            class="next-btn"
          >
            下一步：发布设置 <i class="el-icon-arrow-right"></i>
          </el-button>
        </div>
      </div>
    </div>

    <!-- 步骤3：发布设置 -->
    <div v-show="currentStep === 3" class="step-container step-publish">
      <div class="step-card glass-effect publish-card">
        <div class="step-header">
          <div class="step-indicator">
            <span class="step-number">03</span>
            <h3 class="step-title">发布设置</h3>
          </div>
          <p class="step-description">查看作品预览，完成发布前检查</p>
        </div>

        <div class="publish-content-wrapper">
          <!-- 左侧：发布选项和检查清单 -->
          <div class="publish-left-panel">
            <!-- 发布检查清单 -->
            <div class="publish-section checklist-section">
              <div class="section-header">
                <i class="el-icon-finished section-icon"></i>
                <h4 class="section-title">发布检查清单</h4>
              </div>
              
              <div class="checklist">
                <div class="checklist-item">
                  <el-checkbox v-model="checklist.audioQuality" :disabled="true" class="checklist-checkbox">
                    <span class="checklist-label">音频质量通过检测</span>
                  </el-checkbox>
                </div>
                <div class="checklist-item">
                  <el-checkbox v-model="checklist.metadataComplete" class="checklist-checkbox">
                    <span class="checklist-label">基本信息完整</span>
                  </el-checkbox>
                </div>
                <div class="checklist-item">
                  <el-checkbox v-model="checklist.coverUploaded" class="checklist-checkbox">
                    <span class="checklist-label">封面已上传</span>
                  </el-checkbox>
                </div>

                <div class="checklist-item">
                  <el-checkbox v-model="checklist.termsAccepted" class="checklist-checkbox">
                    <span class="checklist-label">接受服务条款</span>
                  </el-checkbox>
                </div>
              </div>

              <!-- 提交按钮 -->
              <div class="submit-section">
                <el-button
                  type="success"
                  size="large"
                  :loading="isPublishing"
                  :disabled="!canPublish"
                  @click="publishSong"
                  class="publish-btn"
                >
                  <i class="el-icon-upload"></i>
                  {{ isPublishing ? '发布中...' : '立即发布' }}
                </el-button>
                

                
                <p class="submit-hint">
                  点击发布后，作品将进入审核流程，通常需要1-3个工作日
                </p>
              </div>
            </div>
          </div>

          <!-- 右侧：作品预览 -->
          <div class="publish-right-panel">
            <div class="publish-section preview-section">
              <div class="section-header">
                <i class="el-icon-view section-icon"></i>
                <h4 class="section-title">作品预览</h4>
              </div>
              
              <div class="song-preview-card">
                <div class="preview-cover-container">
                  <img 
                    :src="coverPreviewUrl || defaultCover" 
                    alt="专辑封面"
                    class="preview-cover-img"
                    loading="lazy"
                  >
                  <div class="preview-overlay">
                    <div class="overlay-icon">
                      <i class="el-icon-headset"></i>
                    </div>
                  </div>
                </div>
                
                <div class="preview-info">
                  <h4 class="preview-title">{{ songData.title || '歌曲名称' }}</h4>
                  <p class="preview-artist">{{ songData.artist || '艺术家' }}</p>
                  <p class="preview-album">{{ songData.album || '专辑名称' }}</p>
                  
                  <div class="preview-tags">
                    <el-tag size="small" type="info" v-if="songData.explicit" class="tag-explicit">EXPLICIT</el-tag>
                    <el-tag size="small" type="success" v-if="songData.downloadable" class="tag-download">可下载</el-tag>
                  </div>
                  
                  <div class="preview-audio" v-if="audioPreviewUrl">
                    <audio controls class="audio-player">
                      <source :src="audioPreviewUrl" type="audio/mpeg">
                      您的浏览器不支持音频播放
                    </audio>
                  </div>
                  <div v-else class="preview-audio-placeholder">
                    <i class="el-icon-headset"></i>
                    <span>音频预览不可用</span>
                  </div>
                  
                  <div class="preview-meta">
                    <div class="meta-item">
                      <i class="el-icon-time"></i>
                      <span>{{ songData.releaseYear || new Date().getFullYear().toString() }}</span>
                    </div>
                  </div>
                </div>
              </div>
            </div>
          </div>
        </div>

        <div class="step-actions">
          <el-button @click="goToPreviousStep" class="action-btn previous-btn">
            <i class="el-icon-arrow-left"></i> 上一步
          </el-button>
          <el-button type="text" @click="cancelUpload" class="action-btn cancel-btn">取消上传</el-button>
        </div>
      </div>
    </div>

    <!-- 成功提示 -->
    <el-dialog
      title="🎉 提交成功！"
      :visible.sync="successDialogVisible"
      width="500px"
      center
    >
      <div class="success-dialog-content">
        <i class="el-icon-success success-icon"></i>
        <h3>《{{ songData.title }}》已成功提交！</h3>
        <p>您的音乐作品已进入审核流程，审核通过后将在平台展示</p>
        
        <div class="success-actions">
          <el-button type="primary" @click="viewMyUploads">
            查看我的作品
          </el-button>
          <el-button @click="uploadAnother">
            继续上传
          </el-button>
        </div>
      </div>
    </el-dialog>
  </div>
</template>

<script>
export default {
  name: 'MusicUpload',
  data() {
    return {
      // 步骤管理
      currentStep: 1,
      
      // 歌曲数据
      songData: {
        title: '',
        artist: '',
        album: '',
        releaseYear: new Date().getFullYear().toString(),
        audioFile: null,
        coverFile: null,
        explicit: false,
        downloadable: true,

        isrc: '',
        termsAgreed: false,
        duration: null // 真实音频时长
      },
      
      // 检查清单
      checklist: {
        audioQuality: true,
        metadataComplete: false,
        coverUploaded: false,
        termsAccepted: false
      },
      
      // 文件上传状态
      isAudioDragging: false,
      isCoverDragging: false,
      isUploading: false,
      isSaving: false,
      isPublishing: false,
      
      // 上传进度
      uploadProgress: 0,
      uploadedBytes: 0,
      totalBytes: 0,
      uploadStartTime: null,
      
      // 预览URL
      audioPreviewUrl: '',
      coverPreviewUrl: '',
      
      // 成功对话框
      successDialogVisible: false,
      defaultCover: 'https://picsum.photos/300/300?random=music',
      
      // 表单验证规则
      formRules: {
        title: [
          { required: true, message: '请输入歌曲名称', trigger: 'blur' },
          { max: 100, message: '歌曲名称不能超过100个字符', trigger: 'blur' }
        ],
        artist: [
          { required: true, message: '请输入主要歌手', trigger: 'blur' },
          { max: 50, message: '歌手名称不能超过50个字符', trigger: 'blur' }
        ]
      },

      // 用户ID
      userId: localStorage.getItem('userId') || 1
    };
  },
  computed: {
    // 计算上传进度条颜色
    uploadProgressColor() {
      if (this.uploadProgress < 30) return '#e6a23c';
      if (this.uploadProgress < 70) return '#409EFF';
      return '#67c23a';
    },
    
    // 判断是否可以进入下一步
    canProceedToStep2() {
      return this.songData.audioFile !== null && this.songData.coverFile !== null;
    },
    
    // 判断是否可以发布
    canPublish() {
      return Object.values(this.checklist).every(item => item === true);
    }
  },
  watch: {
    'songData.coverFile'(newVal) {
      this.checklist.coverUploaded = !!newVal;
    },
    
    'songData.title'(newVal) {
      this.checklist.metadataComplete = newVal && this.songData.artist;
    },
    
    'songData.artist'(newVal) {
      this.checklist.metadataComplete = this.songData.title && newVal;
    },
    

    
    'songData.termsAgreed'(newVal) {
      this.checklist.termsAccepted = newVal;
    }
  },
  methods: {
    // 步骤管理
    goToNextStep() {
      if (this.currentStep === 1 && this.canProceedToStep2) {
        // 从步骤1到步骤2：只检查音频和封面是否已上传
        this.currentStep++;
      } else if (this.currentStep === 2) {
        // 从步骤2到步骤3：验证表单字段
        this.$refs.songForm.validate((valid) => {
          if (valid) {
            this.currentStep++;
          } else {
            this.$message.error('请完善歌曲信息');
          }
        });
      }
    },
    
    goToPreviousStep() {
      if (this.currentStep > 1) {
        this.currentStep--;
      }
    },
    
    // 音频文件处理
    selectAudioFile() {
      this.$refs.audioInput.click();
    },
    
    handleAudioFileSelect(event) {
      const file = event.target.files[0];
      if (file) {
        this.handleAudioFile(file);
      }
    },
    
    handleAudioDragOver() {
      this.isAudioDragging = true;
    },
    
    handleAudioDrop(event) {
      this.isAudioDragging = false;
      const file = event.dataTransfer.files[0];
      if (file) {
        this.handleAudioFile(file);
      }
    },
    
    handleAudioFile(file) {
      // 检查文件类型
      const allowedTypes = ['audio/mpeg', 'audio/wav', 'audio/flac', 'audio/x-flac'];
      if (!allowedTypes.includes(file.type)) {
        this.$message.error('请上传 MP3、WAV 或 FLAC 格式的音频文件');
        return;
      }
      
      // 检查文件大小（限制50MB）
      if (file.size > 50 * 1024 * 1024) {
        this.$message.error('文件大小不能超过50MB');
        return;
      }
      
      this.songData.audioFile = file;
      this.audioPreviewUrl = URL.createObjectURL(file);
      
      // 自动填充歌曲名
      const fileName = file.name.substring(0, file.name.lastIndexOf('.'));
      if (!this.songData.title) {
        this.songData.title = fileName;
      }
      
      this.$message.success(`音频文件 "${file.name}" 已选择`);
    },
    
    removeAudioFile() {
      this.songData.audioFile = null;
      this.audioPreviewUrl = '';
      this.$message.info('已移除音频文件');
    },
    
    // 封面文件处理
    selectCoverFile() {
      this.$refs.coverInput.click();
    },
    
    handleCoverFileSelect(event) {
      const file = event.target.files[0];
      if (file) {
        this.handleCoverFile(file);
      }
    },
    
    handleCoverDragOver() {
      this.isCoverDragging = true;
    },
    
    handleCoverDrop(event) {
      this.isCoverDragging = false;
      const file = event.dataTransfer.files[0];
      if (file) {
        this.handleCoverFile(file);
      }
    },
    
    handleCoverFile(file) {
      // 检查文件类型
      if (!file.type.startsWith('image/')) {
        this.$message.error('请上传图片文件');
        return;
      }
      
      // 检查文件大小（限制10MB）
      if (file.size > 10 * 1024 * 1024) {
        this.$message.error('封面图片大小不能超过10MB');
        return;
      }
      
      this.songData.coverFile = file;
      const reader = new FileReader();
      reader.onload = (e) => {
        this.coverPreviewUrl = e.target.result;
      };
      reader.readAsDataURL(file);
      
      this.$message.success('封面图片已上传');
    },
    
    removeCoverFile() {
      this.songData.coverFile = null;
      this.coverPreviewUrl = '';
      this.$message.info('已移除封面图片');
    },
    
    // 音频加载处理
    handleAudioLoaded(event) {
      const duration = event.target.duration;
      console.log(`音频时长: ${duration}秒`);
      // 保存真实时长
      this.songData.duration = duration;
    },
    
    // 发布相关方法
    async publishSong() {
      try {
        if (!this.canPublish) {
          this.$message.error('请完成所有检查项');
          return;
        }

        this.isPublishing = true;
        
        // 创建 FormData
        const formData = new FormData();
        formData.append('songName', this.songData.title);
        formData.append('artist', this.songData.artist);
        formData.append('audio', this.songData.audioFile);
        formData.append('cover', this.songData.coverFile);
        formData.append('userId', this.userId);
        formData.append('userType', 'creator'); // 音乐人类型
        
        // 显示上传进度
        this.uploadProgress = 0;
        this.uploadStartTime = Date.now();
        this.totalBytes = this.songData.audioFile.size + this.songData.coverFile.size;
        
        // 调用上传API
        const response = await this.$axios.post('/api/upload/submit', formData, {
          headers: {
            'Content-Type': 'multipart/form-data'
          },
          onUploadProgress: (progressEvent) => {
            if (progressEvent.total) {
              const progress = Math.round((progressEvent.loaded * 100) / progressEvent.total);
              this.uploadProgress = progress;
              this.uploadedBytes = progressEvent.loaded;
            }
          }
        });
        
        if (response.data.success) {
          this.isPublishing = false;
          this.successDialogVisible = true;
          this.$message.success('作品已提交，等待审核！');
        } else {
          throw new Error(response.data.message || '发布失败');
        }
        
      } catch (error) {
        console.error('发布失败:', error);
        this.$message.error(error.response?.data?.message || '发布失败，请重试');
        this.isPublishing = false;
        this.uploadProgress = 0;
      }
    },
    

    
    uploadAnother() {
      this.resetForm();
      this.successDialogVisible = false;
      this.currentStep = 1;
    },
    
    cancelUpload() {
      this.$confirm('确定要取消上传吗？未保存的修改将会丢失', '提示', {
        confirmButtonText: '确定',
        cancelButtonText: '取消',
        type: 'warning'
      }).then(() => {
        this.resetForm();
        this.$message.info('已取消上传');
      }).catch(() => {});
    },
    
    resetForm() {
      this.currentStep = 1;
      this.songData = {
        title: '',
        artist: '',
        album: '',
        releaseYear: new Date().getFullYear().toString(),
        audioFile: null,
        coverFile: null,
        explicit: false,
        downloadable: true,

        isrc: '',
        termsAgreed: false
      };

      this.checklist = {
        audioQuality: true,
        metadataComplete: false,
        coverUploaded: false,

        termsAccepted: false
      };
      this.audioPreviewUrl = '';
      this.coverPreviewUrl = '';
      this.uploadProgress = 0;
      this.uploadedBytes = 0;
      this.totalBytes = 0;
    },
    
    // 辅助方法
    formatFileSize(bytes) {
      if (!bytes || bytes === 0) return '0 Bytes';
      const k = 1024;
      const sizes = ['Bytes', 'KB', 'MB', 'GB'];
      const i = Math.floor(Math.log(bytes) / Math.log(k));
      return parseFloat((bytes / Math.pow(k, i)).toFixed(2)) + ' ' + sizes[i];
    },
    
    estimateDuration(file) {
      // 简单估算：假设平均比特率 192kbps
      const bitrate = 192 * 1000 / 8; // 字节/秒
      const duration = file.size / bitrate;
      const minutes = Math.floor(duration / 60);
      const seconds = Math.floor(duration % 60);
      return `${minutes}:${seconds.toString().padStart(2, '0')}`;
    },
    
    getAudioQuality(file) {
      if (file.type.includes('flac')) return '无损';
      if (file.type.includes('wav')) return '高保真';
      return '标准';
    },
    
    getRandomHeight() {
      return Math.floor(Math.random() * 30) + 5;
    },
    
    // 格式化时长
    formatDuration(duration) {
      if (typeof duration === 'number') {
        const minutes = Math.floor(duration / 60);
        const seconds = Math.floor(duration % 60);
        return `${minutes}:${seconds.toString().padStart(2, '0')}`;
      }
      return duration;
    },
    
    calculateRemainingTime() {
      if (this.uploadProgress === 0) return '计算中...';
      if (this.uploadProgress >= 100) return '已完成';
      
      const elapsedTime = Date.now() - this.uploadStartTime;
      const estimatedTotalTime = elapsedTime / (this.uploadProgress / 100);
      const remainingTime = estimatedTotalTime - elapsedTime;
      
      const minutes = Math.floor(remainingTime / 60000);
      const seconds = Math.floor((remainingTime % 60000) / 1000);
      
      if (minutes > 0) {
        return `${minutes}分${seconds}秒`;
      } else {
        return `${seconds}秒`;
      }
    },
    

    
    // 导航方法
    viewMyUploads() {
      this.$router.push('/creator/uploads');
    },
    
    showGuidelines() {
      this.$message({
        message: '上传指南：请确保你拥有作品的完整版权，上传高质量音频文件，提供准确的歌曲信息。',
        type: 'info',
        duration: 5000
      });
    }
  }
};
</script>

<style scoped>
.music-upload-container {
  max-width: 1000px;
  margin: 0 auto;
  padding: 24px;
  min-height: 100vh;
  background: #f8f9fa;
}

/* 页面头部 */
.page-header {
  display: flex;
  justify-content: space-between;
  align-items: flex-start;
  margin-bottom: 32px;
  padding: 24px;
  background: white;
  border-radius: 12px;
  box-shadow: 0 2px 12px rgba(0, 0, 0, 0.08);
  animation: fadeIn 0.5s ease;
}

.header-left .page-title {
  font-size: 28px;
  font-weight: 700;
  color: #2c3e50;
  margin-bottom: 8px;
}

.header-left .page-subtitle {
  font-size: 16px;
  color: #7f8c8d;
  margin: 0;
}

/* 深色模式样式 */
.dark-mode .music-upload-container {
  background: var(--color-bg-primary);
}

.dark-mode .page-header {
  background: var(--glass-bg-white);
  border: 1px solid var(--glass-border);
  box-shadow: var(--glass-shadow);
}

.dark-mode .header-left .page-title {
  color: var(--color-text-primary);
}

.dark-mode .header-left .page-subtitle {
  color: var(--color-text-secondary);
}

/* 创作流程步骤 */
.creation-steps {
  margin-bottom: 40px;
  animation: fadeIn 0.5s ease 0.1s both;
}

.step-icon {
  width: 32px;
  height: 32px;
  border-radius: 50%;
  background: #f0f2f5;
  display: flex;
  align-items: center;
  justify-content: center;
  color: #c0c4cc;
  font-size: 16px;
}

.step-icon.active {
  background: #409EFF;
  color: white;
}

:deep(.el-step__head.is-success .step-icon) {
  background: #67c23a;
  color: white;
}

:deep(.el-step__title.is-success) {
  color: #67c23a;
}

/* 步骤容器 */
.step-container {
  animation: fadeIn 0.5s ease;
}

@keyframes fadeIn {
  from { opacity: 0; transform: translateY(20px); }
  to { opacity: 1; transform: translateY(0); }
}

.step-card {
  background: #ffffff;
  border-radius: 16px;
  padding: 32px;
  border: 1px solid #e9ecef;
  box-shadow: 0 8px 32px rgba(0, 0, 0, 0.08);
  margin-bottom: 32px;
}

.step-header {
  margin-bottom: 32px;
  padding-bottom: 20px;
  border-bottom: 1px solid rgba(0, 0, 0, 0.1);
}

.step-indicator {
  display: flex;
  align-items: center;
  gap: 16px;
  margin-bottom: 8px;
}

.step-indicator .step-number {
  font-size: 32px;
  font-weight: 800;
  color: #667eea;
  opacity: 0.3;
}

.step-indicator .step-title {
  font-size: 24px;
  font-weight: 600;
  color: #2c3e50;
  margin: 0;
}

.step-description {
  font-size: 16px;
  color: #6c757d;
  margin-left: 48px;
}

/* 深色模式 - 步骤指示器和卡片 */
.dark-mode .step-icon {
  background: var(--glass-bg-white-light);
  color: var(--color-text-secondary);
}

.dark-mode .step-icon.active {
  background: var(--color-primary);
  color: white;
}

.dark-mode :deep(.el-step__title) {
  color: var(--color-text-primary);
}

.dark-mode :deep(.el-step__description) {
  color: var(--color-text-secondary);
}

.dark-mode .step-card {
  background: var(--glass-bg-white);
  border: 1px solid var(--glass-border);
  box-shadow: var(--glass-shadow);
}

.dark-mode .step-header {
  border-bottom: 1px solid var(--glass-border);
}

.dark-mode .step-indicator .step-number {
  color: var(--color-primary);
  opacity: 0.5;
}

.dark-mode .step-indicator .step-title {
  color: var(--color-text-primary);
}

.dark-mode .step-description {
  color: var(--color-text-secondary);
}

/* 上传网格 */
.upload-grid {
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: 24px;
  margin-bottom: 32px;
}

@media (max-width: 900px) {
  .upload-grid {
    grid-template-columns: 1fr;
  }
}

.upload-card {
  background: #ffffff;
  border-radius: 12px;
  padding: 24px;
  border: 1px solid #e9ecef;
  transition: all 0.3s ease;
}

.upload-card:hover {
  box-shadow: 0 4px 20px rgba(0, 0, 0, 0.1);
  transform: translateY(-2px);
}

.upload-header {
  display: flex;
  align-items: center;
  gap: 16px;
  margin-bottom: 20px;
}

.upload-icon-wrapper {
  width: 48px;
  height: 48px;
  border-radius: 12px;
  background: linear-gradient(135deg, #667eea 0%, #764ba2 100%);
  display: flex;
  align-items: center;
  justify-content: center;
}

.upload-icon-wrapper i {
  font-size: 24px;
  color: white;
}

.upload-title h4 {
  font-size: 18px;
  font-weight: 600;
  color: #2c3e50;
  margin: 0 0 4px 0;
}

.upload-title p {
  font-size: 14px;
  color: #7f8c8d;
  margin: 0;
}

/* 上传区域 */
.upload-area {
  border: 2px dashed #dcdfe6;
  border-radius: 12px;
  padding: 40px 24px;
  text-align: center;
  transition: all 0.3s ease;
  background: #ffffff;
  min-height: 280px;
  display: flex;
  flex-direction: column;
  justify-content: center;
  align-items: center;
}

.upload-area.dragging {
  border-color: #409EFF;
  background: #f0f9ff;
  transform: scale(1.01);
}

.upload-area.has-file {
  border-style: solid;
  border-color: #67c23a;
  padding: 24px;
  min-height: auto;
}

.upload-placeholder {
  padding: 16px;
}

.upload-icon {
  margin-bottom: 20px;
}

.upload-icon i {
  font-size: 64px;
  color: #c0c4cc;
}

.upload-placeholder h4 {
  font-size: 18px;
  font-weight: 600;
  color: #2c3e50;
  margin-bottom: 12px;
}

.select-btn {
  padding: 10px 28px;
  font-size: 14px;
  border-radius: 25px;
  margin-top: 16px;
  background: linear-gradient(135deg, #667eea 0%, #764ba2 100%);
  border: none;
}

.select-btn:hover {
  transform: translateY(-2px);
  box-shadow: 0 4px 12px rgba(102, 126, 234, 0.3);
}

/* 文件预览 */
.file-preview {
  width: 100%;
}

.file-info {
  display: flex;
  align-items: center;
  gap: 16px;
  margin-bottom: 20px;
  padding: 16px;
  background: #f8f9fa;
  border-radius: 8px;
  border: 1px solid #e9ecef;
}

.file-icon {
  width: 56px;
  height: 56px;
  border-radius: 10px;
  display: flex;
  align-items: center;
  justify-content: center;
}

.file-icon.audio {
  background: linear-gradient(135deg, #667eea 0%, #764ba2 100%);
}

.file-icon.audio i {
  font-size: 24px;
  color: white;
}

.file-details {
  flex: 1;
}

.file-details h5 {
  font-size: 16px;
  font-weight: 600;
  color: #2c3e50;
  margin-bottom: 8px;
  word-break: break-all;
}

.file-meta {
  display: flex;
  gap: 16px;
  font-size: 13px;
  color: #7f8c8d;
}

.file-meta span {
  display: flex;
  align-items: center;
  gap: 4px;
}

.remove-btn {
  color: #f56c6c;
  font-size: 18px;
}

/* 音频波形 */
.waveform-preview {
  margin: 16px 0;
}

.waveform-visual {
  display: flex;
  align-items: flex-end;
  justify-content: center;
  gap: 2px;
  height: 48px;
  padding: 12px;
  background: #f8f9fa;
  border-radius: 8px;
}

.wave-bar {
  width: 3px;
  background: #409EFF;
  border-radius: 2px;
  animation: wave 1s ease-in-out infinite;
  animation-delay: calc(var(--i) * 0.05s);
}

@keyframes wave {
  0%, 100% { transform: scaleY(1); }
  50% { transform: scaleY(1.5); }
}

.audio-player-container {
  margin-top: 16px;
}

.audio-player {
  width: 100%;
  border-radius: 8px;
}

/* 封面预览 */
.cover-area {
  min-height: 320px;
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
}

.cover-preview-container {
  width: 100%;
  display: flex;
  flex-direction: column;
  gap: 20px;
  align-items: center;
}

.cover-image-wrapper {
  position: relative;
  width: 100%;
  max-width: 300px;
  aspect-ratio: 1/1;
  margin: 0 auto;
  border-radius: 16px;
  overflow: hidden;
  background: #f8f9fa;
  border: 2px dashed #dcdfe6;
}

.cover-image {
  width: 100%;
  height: 100%;
  object-fit: cover;
}

.cover-overlay {
  position: absolute;
  top: 0;
  left: 0;
  right: 0;
  bottom: 0;
  background: rgba(0, 0, 0, 0.5);
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 16px;
  opacity: 0;
  transition: opacity 0.3s;
}

.cover-image-wrapper:hover .cover-overlay {
  opacity: 1;
}

.cover-remove-btn {
  color: white;
  font-size: 20px;
}

.cover-info {
  padding: 16px;
  background: #f8f9fa;
  border-radius: 8px;
  font-size: 14px;
  color: #6c757d;
  border: 1px solid #e9ecef;
  width: 100%;
  max-width: 300px;
}

.cover-info p {
  margin: 8px 0;
  display: flex;
  align-items: center;
  gap: 8px;
}

/* 深色模式 - 上传区域和文件预览 */
.dark-mode .upload-card {
  background: var(--glass-bg-white);
  border: 1px solid var(--glass-border);
}

.dark-mode .upload-title h4 {
  color: var(--color-text-primary);
}

.dark-mode .upload-title p {
  color: var(--color-text-secondary);
}

.dark-mode .upload-area {
  border-color: var(--glass-border);
  background: var(--glass-bg-white-light);
}

.dark-mode .upload-area.dragging {
  border-color: var(--color-primary);
  background: rgba(108, 92, 231, 0.1);
}

.dark-mode .upload-area.has-file {
  border-color: var(--color-success);
}

.dark-mode .upload-icon i {
  color: var(--color-text-secondary);
}

.dark-mode .upload-placeholder h4 {
  color: var(--color-text-primary);
}

.dark-mode .file-info {
  background: var(--glass-bg-white-light);
  border: 1px solid var(--glass-border);
}

.dark-mode .file-details h5 {
  color: var(--color-text-primary);
}

.dark-mode .file-meta {
  color: var(--color-text-secondary);
}

.dark-mode .remove-btn {
  color: var(--color-error);
}

.dark-mode .waveform-visual {
  background: var(--glass-bg-white-light);
}

.dark-mode .wave-bar {
  background: var(--color-primary);
}

.dark-mode .cover-image-wrapper {
  background: var(--glass-bg-white-light);
  border-color: var(--glass-border);
}

.dark-mode .cover-info {
  background: var(--glass-bg-white-light);
  border: 1px solid var(--glass-border);
  color: var(--color-text-secondary);
}

/* 表单网格 */
.form-grid {
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: 32px;
  margin-bottom: 32px;
}

@media (max-width: 1100px) {
  .form-grid {
    grid-template-columns: 1fr;
  }
}

.form-card {
  background: #ffffff;
  border-radius: 12px;
  padding: 24px;
  border: 1px solid #e9ecef;
}

.card-header {
  display: flex;
  align-items: center;
  gap: 16px;
  margin-bottom: 24px;
  padding-bottom: 16px;
  border-bottom: 1px solid #f0f0f0;
}

.card-icon {
  width: 48px;
  height: 48px;
  border-radius: 12px;
  background: linear-gradient(135deg, #667eea 0%, #764ba2 100%);
  display: flex;
  align-items: center;
  justify-content: center;
}

.card-icon i {
  font-size: 24px;
  color: white;
}

.card-title h4 {
  font-size: 20px;
  font-weight: 600;
  color: #2c3e50;
  margin: 0 0 4px 0;
}

.card-title p {
  font-size: 14px;
  color: #7f8c8d;
  margin: 0;
}

.song-form {
  margin-top: 8px;
}

.form-input {
  width: 100%;
}

.form-row {
  display: flex;
  gap: 20px;
  margin-bottom: 20px;
}

.form-item-half {
  flex: 1;
}

.form-item-full {
  width: 100%;
}

:deep(.el-input__prefix) {
  display: flex;
  align-items: center;
  padding-left: 12px;
}

/* 高级设置 */
.advanced-settings {
  background: rgba(248, 248, 248, 0.8);
  border-radius: 12px;
}

.setting-item {
  margin-bottom: 28px;
}

.setting-item:last-child {
  margin-bottom: 0;
}

.setting-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 8px;
}

.setting-label {
  display: block;
  font-size: 15px;
  color: #606266;
  font-weight: 500;
}

.setting-hint {
  font-size: 13px;
  color: #909399;
  margin-top: 8px;
  line-height: 1.5;
}



/* 上传进度 */
.upload-progress-container {
  background: #ffffff;
  border-radius: 12px;
  padding: 24px;
  border: 1px solid #e9ecef;
  margin-top: 32px;
}

.progress-header {
  display: flex;
  justify-content: space-between;
  margin-bottom: 16px;
  font-weight: 600;
  font-size: 16px;
  color: #303133;
}

.progress-stats {
  display: flex;
  justify-content: space-between;
  margin-top: 16px;
  font-size: 14px;
  color: #7f8c8d;
}

/* 深色模式 - 表单和设置 */
.dark-mode .form-card {
  background: var(--glass-bg-white);
  border: 1px solid var(--glass-border);
}

.dark-mode .advanced-settings {
  background: var(--glass-bg-white-light);
}

.dark-mode .card-header {
  border-bottom: 1px solid var(--glass-border);
}

.dark-mode .card-title h4 {
  color: var(--color-text-primary);
}

.dark-mode .card-title p {
  color: var(--color-text-secondary);
}

.dark-mode :deep(.el-input__inner) {
  background-color: var(--glass-bg-white-light);
  border-color: var(--glass-border);
  color: var(--color-text-primary);
}

.dark-mode :deep(.el-input__inner:focus) {
  border-color: var(--color-primary);
  box-shadow: 0 0 0 2px rgba(108, 92, 231, 0.3);
}

.dark-mode :deep(.el-input__prefix-inner) {
  color: var(--color-text-secondary);
}

.dark-mode :deep(.el-date-picker__input) {
  background-color: var(--glass-bg-white-light);
  border-color: var(--glass-border);
  color: var(--color-text-primary);
}

.dark-mode :deep(.el-date-picker__input:focus) {
  border-color: var(--color-primary);
  box-shadow: 0 0 0 2px rgba(108, 92, 231, 0.3);
}

.dark-mode :deep(.el-textarea__inner) {
  background-color: var(--glass-bg-white-light);
  border-color: var(--glass-border);
  color: var(--color-text-primary);
}

.dark-mode :deep(.el-textarea__inner:focus) {
  border-color: var(--color-primary);
  box-shadow: 0 0 0 2px rgba(108, 92, 231, 0.3);
}

.dark-mode .setting-label {
  color: var(--color-text-primary);
}

.dark-mode .setting-hint {
  color: var(--color-text-secondary);
}

.dark-mode :deep(.el-switch__core) {
  background-color: var(--glass-bg-white-light);
  border-color: var(--glass-border);
}

.dark-mode :deep(.el-switch.is-active .el-switch__core) {
  background-color: var(--color-primary);
  border-color: var(--color-primary);
}

.dark-mode .upload-progress-container {
  background: var(--glass-bg-white);
  border: 1px solid var(--glass-border);
}

.dark-mode .progress-header {
  color: var(--color-text-primary);
}

.dark-mode .progress-stats {
  color: var(--color-text-secondary);
}

.dark-mode :deep(.el-progress__bar) {
  background-color: var(--glass-bg-white-light);
}


/* 发布设置步骤 */
.step-publish {
  animation: fadeIn 0.5s ease 0.1s both;
}

.publish-card {
  padding: 32px;
}

.publish-content-wrapper {
  display: grid;
  grid-template-columns: 1fr 380px;
  gap: 40px;
  margin-bottom: 32px;
}

@media (max-width: 1100px) {
  .publish-content-wrapper {
    grid-template-columns: 1fr;
  }
}

/* 左侧面板 */
.publish-left-panel {
  display: flex;
  flex-direction: column;
  gap: 32px;
}

/* 发布选项 */
.publish-section {
  background: #ffffff;
  border-radius: 16px;
  padding: 28px;
  border: 1px solid #e9ecef;
  box-shadow: 0 4px 16px rgba(0, 0, 0, 0.05);
}

.publish-section .section-header {
  display: flex;
  align-items: center;
  gap: 16px;
  margin-bottom: 28px;
  padding-bottom: 20px;
  border-bottom: 1px solid #f0f0f0;
}

.publish-section .section-icon {
  font-size: 24px;
  color: #409EFF;
  width: 48px;
  height: 48px;
  border-radius: 12px;
  background: #ecf5ff;
  display: flex;
  align-items: center;
  justify-content: center;
}

.publish-section .section-title {
  font-size: 20px;
  font-weight: 600;
  color: #2c3e50;
  margin: 0;
}

/* 检查清单 */
.checklist {
  display: flex;
  flex-direction: column;
  gap: 20px;
  margin-bottom: 32px;
}

.checklist-item {
  display: flex;
  align-items: center;
}

.checklist-checkbox {
  width: 100%;
  display: flex;
  align-items: center;
  gap: 16px;
  padding: 16px;
  background: #f9f9f9;
  border-radius: 10px;
  transition: background 0.3s ease;
}

.checklist-checkbox:hover {
  background: #f0f9ff;
}

.checklist-label {
  font-size: 16px;
  color: #303133;
  font-weight: 500;
}

/* 提交按钮 */
.submit-section {
  margin-top: 32px;
  display: flex;
  flex-direction: column;
  gap: 20px;
  align-items: center;
}

.publish-btn {
  width: 100%;
  max-width: 320px;
  height: 56px;
  font-size: 18px;
  font-weight: 600;
  border-radius: 12px;
  transition: all 0.3s ease;
  background: linear-gradient(135deg, #67c23a 0%, #85ce61 100%);
  border: none;
}

.publish-btn:hover:not(:disabled) {
  transform: translateY(-2px);
  box-shadow: 0 8px 24px rgba(103, 194, 58, 0.3);
}

.draft-btn {
  width: 100%;
  max-width: 320px;
  height: 56px;
  font-size: 18px;
  border-radius: 12px;
  transition: all 0.3s ease;
}

.draft-btn:hover {
  transform: translateY(-2px);
  box-shadow: 0 8px 24px rgba(144, 147, 153, 0.3);
}

.submit-hint {
  font-size: 14px;
  color: #909399;
  text-align: center;
  margin: 16px 0 0 0;
  line-height: 1.6;
}

/* 右侧面板 - 作品预览 */
.publish-right-panel {
  position: sticky;
  top: 32px;
  align-self: start;
}

.preview-section {
  position: relative;
}

.song-preview-card {
  display: flex;
  flex-direction: column;
  gap: 24px;
  background: white;
  border-radius: 16px;
  padding: 24px;
  border: 1px solid #e9ecef;
  box-shadow: 0 8px 32px rgba(0, 0, 0, 0.08);
}

.preview-cover-container {
  position: relative;
  width: 100%;
  aspect-ratio: 1/1;
  border-radius: 12px;
  overflow: hidden;
  background: #f0f0f0;
  box-shadow: 0 8px 24px rgba(0, 0, 0, 0.15);
  transition: transform 0.3s ease;
}

.preview-cover-container:hover {
  transform: scale(1.02);
}

.preview-cover-img {
  width: 100%;
  height: 100%;
  object-fit: cover;
}

.preview-overlay {
  position: absolute;
  top: 0;
  left: 0;
  right: 0;
  bottom: 0;
  background: rgba(0, 0, 0, 0.4);
  display: flex;
  align-items: center;
  justify-content: center;
  opacity: 0;
  transition: opacity 0.3s ease;
}

.preview-cover-container:hover .preview-overlay {
  opacity: 1;
}

.overlay-icon {
  width: 64px;
  height: 64px;
  border-radius: 50%;
  background: rgba(255, 255, 255, 0.9);
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 28px;
  color: #409EFF;
}

.preview-info {
  display: flex;
  flex-direction: column;
  gap: 12px;
}

.preview-title {
  font-size: 22px;
  font-weight: 700;
  color: #2c3e50;
  margin: 0;
  line-height: 1.3;
}

.preview-artist {
  font-size: 16px;
  color: #409EFF;
  margin: 0;
  font-weight: 500;
}

.preview-album {
  font-size: 14px;
  color: #909399;
  margin: 0;
}

.preview-tags {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
  margin-top: 8px;
}

.tag-genre {
  background: #ecf5ff;
  color: #409EFF;
  border-color: #d9ecff;
  font-weight: 500;
}

.tag-explicit {
  background: #fff1f0;
  color: #f56c6c;
  border-color: #ffccc7;
  font-weight: 500;
}

.tag-download {
  background: #f0f9eb;
  color: #67c23a;
  border-color: #e1f3d8;
  font-weight: 500;
}

.preview-audio {
  margin-top: 20px;
}

.preview-audio .audio-player {
  width: 100%;
  border-radius: 10px;
  background: #f9f9f9;
  padding: 12px;
}

.preview-audio-placeholder {
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 16px;
  padding: 24px;
  background: #f5f7fa;
  border-radius: 10px;
  color: #909399;
  font-size: 16px;
  border: 1px dashed #dcdfe6;
}

.preview-meta {
  display: flex;
  gap: 24px;
  margin-top: 20px;
  font-size: 14px;
  color: #606266;
}

.meta-item {
  display: flex;
  align-items: center;
  gap: 8px;
}

/* 深色模式 - 发布设置和预览 */
.dark-mode .publish-section {
  background: var(--glass-bg-white);
  border: 1px solid var(--glass-border);
  box-shadow: var(--glass-shadow);
}

.dark-mode .publish-section .section-header {
  border-bottom: 1px solid var(--glass-border);
}

.dark-mode .publish-section .section-icon {
  background: rgba(108, 92, 231, 0.2);
  color: var(--color-primary);
}

.dark-mode .publish-section .section-title {
  color: var(--color-text-primary);
}

.dark-mode .checklist-checkbox {
  background: var(--glass-bg-white-light);
}

.dark-mode .checklist-checkbox:hover {
  background: rgba(108, 92, 231, 0.1);
}

.dark-mode .checklist-label {
  color: var(--color-text-primary);
}

.dark-mode .submit-hint {
  color: var(--color-text-secondary);
}

.dark-mode .song-preview-card {
  background: var(--glass-bg-white);
  border: 1px solid var(--glass-border);
  box-shadow: var(--glass-shadow);
}

.dark-mode .preview-cover-container {
  background: var(--glass-bg-white-light);
}

.dark-mode .overlay-icon {
  background: rgba(52, 73, 94, 0.9);
  color: var(--color-primary);
}

.dark-mode .preview-title {
  color: var(--color-text-primary);
}

.dark-mode .preview-artist {
  color: var(--color-primary);
}

.dark-mode .preview-album {
  color: var(--color-text-secondary);
}

.dark-mode .tag-genre {
  background: rgba(108, 92, 231, 0.2);
  color: var(--color-primary);
  border-color: rgba(108, 92, 231, 0.3);
}

.dark-mode .tag-explicit {
  background: rgba(255, 107, 107, 0.2);
  color: var(--color-error);
  border-color: rgba(255, 107, 107, 0.3);
}

.dark-mode .tag-download {
  background: rgba(0, 184, 148, 0.2);
  color: var(--color-success);
  border-color: rgba(0, 184, 148, 0.3);
}

.dark-mode .preview-audio .audio-player {
  background: var(--glass-bg-white-light);
}

.dark-mode .preview-audio-placeholder {
  background: var(--glass-bg-white-light);
  border-color: var(--glass-border);
  color: var(--color-text-secondary);
}

.dark-mode .preview-meta {
  color: var(--color-text-secondary);
}

.dark-mode :deep(.el-checkbox__inner) {
  background-color: var(--glass-bg-white-light);
  border-color: var(--glass-border);
}

.dark-mode :deep(.el-checkbox__input.is-checked .el-checkbox__inner) {
  background-color: var(--color-primary);
  border-color: var(--color-primary);
}


/* 步骤操作按钮 */
.step-actions {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-top: 40px;
  padding-top: 32px;
  border-top: 1px solid #e9ecef;
}

.action-btn {
  padding: 12px 32px;
  border-radius: 10px;
  font-weight: 500;
  transition: all 0.3s ease;
}

.previous-btn:hover {
  background: #f5f7fa;
}

.cancel-btn {
  color: #909399;
}

.cancel-btn:hover {
  color: #606266;
  background: #f5f7fa;
}

.next-btn {
  padding: 14px 36px;
  background: linear-gradient(135deg, #667eea 0%, #764ba2 100%);
  border: none;
}

.next-btn:hover {
  transform: translateY(-2px);
  box-shadow: 0 8px 20px rgba(102, 126, 234, 0.3);
}

/* 成功对话框 */
.success-dialog-content {
  text-align: center;
  padding: 32px;
}

.success-icon {
  font-size: 80px;
  color: #67c23a;
  margin-bottom: 32px;
}

.success-dialog-content h3 {
  font-size: 24px;
  font-weight: 600;
  color: #2c3e50;
  margin-bottom: 16px;
}

.success-dialog-content p {
  color: #7f8c8d;
  margin-bottom: 40px;
  line-height: 1.6;
  font-size: 16px;
}

.success-actions {
  display: flex;
  gap: 20px;
  justify-content: center;
}

/* 深色模式 - 按钮和交互元素 */
.dark-mode .step-actions {
  border-top: 1px solid var(--glass-border);
}

.dark-mode .action-btn:hover {
  background: var(--glass-bg-white-light);
}

.dark-mode .cancel-btn {
  color: var(--color-text-secondary);
}

.dark-mode .cancel-btn:hover {
  color: var(--color-text-primary);
  background: var(--glass-bg-white-light);
}

.dark-mode .next-btn {
  background: linear-gradient(135deg, var(--color-primary) 0%, var(--color-primary-dark) 100%);
}

.dark-mode .next-btn:hover {
  box-shadow: 0 8px 20px rgba(108, 92, 231, 0.3);
}

.dark-mode .publish-btn {
  background: linear-gradient(135deg, var(--color-success) 0%, #00a085 100%);
}

.dark-mode .publish-btn:hover:not(:disabled) {
  box-shadow: 0 8px 24px rgba(0, 184, 148, 0.3);
}

.dark-mode .draft-btn {
  background: var(--glass-bg-white-light);
  border: 1px solid var(--glass-border);
  color: var(--color-text-primary);
}

.dark-mode .draft-btn:hover {
  box-shadow: 0 8px 24px rgba(108, 92, 231, 0.2);
}

.dark-mode :deep(.el-button) {
  --el-button-text-color: var(--color-text-primary);
  --el-button-bg-color: var(--glass-bg-white-light);
  --el-button-border-color: var(--glass-border);
}

.dark-mode :deep(.el-button--primary) {
  --el-button-text-color: white;
  --el-button-bg-color: var(--color-primary);
  --el-button-border-color: var(--color-primary);
}

.dark-mode :deep(.el-button--success) {
  --el-button-text-color: white;
  --el-button-bg-color: var(--color-success);
  --el-button-border-color: var(--color-success);
}

.dark-mode :deep(.el-button--info) {
  --el-button-text-color: var(--color-text-primary);
  --el-button-bg-color: var(--glass-bg-white-light);
  --el-button-border-color: var(--glass-border);
}

.dark-mode :deep(.el-dialog) {
  background: var(--glass-bg-white);
  border: 1px solid var(--glass-border);
  box-shadow: var(--glass-shadow);
}

.dark-mode :deep(.el-dialog__header) {
  border-bottom: 1px solid var(--glass-border);
}

.dark-mode :deep(.el-dialog__title) {
  color: var(--color-text-primary);
}

.dark-mode .success-dialog-content h3 {
  color: var(--color-text-primary);
}

.dark-mode .success-dialog-content p {
  color: var(--color-text-secondary);
}

.dark-mode .success-icon {
  color: var(--color-success);
}

/* 深色模式 - 响应式调整 */
@media (max-width: 768px) {
  .dark-mode .step-actions {
    border-top: 1px solid var(--glass-border);
  }
}


/* 响应式调整 */
@media (max-width: 768px) {
  .music-upload-container {
    padding: 16px;
  }
  
  .page-header {
    flex-direction: column;
    gap: 16px;
    text-align: center;
    padding: 20px;
  }
  
  .creation-steps {
    margin-bottom: 24px;
  }
  
  :deep(.el-step__title) {
    font-size: 12px;
  }
  
  :deep(.el-step__description) {
    font-size: 10px;
  }
  
  .step-card {
    padding: 24px 16px;
  }
  
  .step-indicator .step-number {
    font-size: 28px;
  }
  
  .step-indicator .step-title {
    font-size: 20px;
  }
  
  .step-description {
    margin-left: 0;
    text-align: center;
    font-size: 14px;
  }
  
  .upload-area {
    padding: 32px 16px;
    min-height: 280px;
  }
  
  .upload-grid,
  .form-grid,
  .publish-content-wrapper {
    gap: 20px;
  }
  
  .form-row {
    flex-direction: column;
    gap: 16px;
  }
  
  .file-meta {
    flex-direction: column;
    gap: 8px;
    align-items: flex-start;
  }
  
  .publish-btn,
  .draft-btn {
    width: 100%;
    margin-bottom: 12px;
  }
  
  .step-actions {
    flex-direction: column;
    gap: 16px;
  }
  
  .step-actions .el-button {
    width: 100%;
  }
  
  .success-actions {
    flex-direction: column;
  }
  
  .publish-section .section-header {
    flex-direction: column;
    gap: 12px;
    text-align: center;
  }
  
  .checklist-checkbox {
    padding: 12px;
  }
  
  .song-preview-card {
    padding: 20px;
  }
}

@media (max-width: 480px) {
  .page-header .page-title {
    font-size: 24px;
  }
  
  .step-indicator .step-number {
    font-size: 24px;
  }
  
  .step-indicator .step-title {
    font-size: 18px;
  }
  
  .upload-icon-wrapper {
    width: 40px;
    height: 40px;
  }
  
  .upload-icon-wrapper i {
    font-size: 20px;
  }
  
  .upload-title h4 {
    font-size: 16px;
  }
  
  .upload-title p {
    font-size: 12px;
  }
  
  .card-icon {
    width: 40px;
    height: 40px;
  }
  
  .card-icon i {
    font-size: 20px;
  }
  
  .card-title h4 {
    font-size: 18px;
  }
  
  .section-header .section-icon {
    width: 40px;
    height: 40px;
    font-size: 20px;
  }
  
  .section-title {
    font-size: 18px;
  }
}
</style>