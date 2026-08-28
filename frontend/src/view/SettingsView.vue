<template>
  <div class="settings-view">
    <!-- 页面标题区域 -->
    <div class="page-header">
      <div class="header-content">
        <div class="title-section">
          <h1 class="page-title">设置</h1>
          <p class="page-description">自定义您的应用主题和显示偏好</p>
        </div>
      </div>
    </div>

    <!-- 主内容区域 -->
    <div class="content-section">
      <div class="main-grid">
        <!-- 左侧主内容 -->
        <div class="main-content">
          <!-- 主题设置卡片 -->
          <div class="settings-card">
            <h2 class="card-title">主题设置</h2>
            <div class="theme-settings">
              <!-- 主题色选择 -->
              <div class="setting-item">
                <label class="setting-label">主题色</label>
                <div class="theme-colors">
                  <div 
                    v-for="theme in themeColors" 
                    :key="theme.name"
                    class="color-option"
                    :class="{ active: currentTheme === theme.name }"
                    :style="{ '--theme-color': theme.primary }"
                    @click="changeTheme(theme.name)"
                  >
                    <span class="color-dot"></span>
                    <span class="color-name">{{ theme.displayName }}</span>
                  </div>
                </div>
              </div>

              <!-- 深色模式切换 -->
              <div class="setting-item">
                <label class="setting-label">深色模式</label>
                <div class="toggle-switch">
                  <el-switch 
                    v-model="darkMode" 
                    active-color="var(--color-primary)"
                    @change="toggleDarkMode"
                  />
                </div>
              </div>



              <!-- 自定义字体颜色设置 -->
              <div class="setting-item">
                <label class="setting-label">字体颜色</label>
                <div class="font-color-settings">
                  <div class="color-picker-group">
                    <div class="color-picker-item">
                      <label class="color-picker-label">主要文本</label>
                      <div class="color-picker-wrapper">
                        <el-color-picker 
                          v-model="customTextColor.primary" 
                          show-alpha
                          @change="updateCustomTextColor"
                          placeholder="默认"
                        />
                      </div>
                    </div>
                    <div class="color-picker-item">
                      <label class="color-picker-label">次要文本</label>
                      <div class="color-picker-wrapper">
                        <el-color-picker 
                          v-model="customTextColor.secondary" 
                          show-alpha
                          @change="updateCustomTextColor"
                          placeholder="默认"
                        />
                      </div>
                    </div>
                  </div>
                </div>
              </div>

              <!-- 自定义背景色设置 -->
              <div class="setting-item">
                <label class="setting-label">背景色</label>
                <div class="font-color-settings">
                  <div class="color-picker-group">
                    <div class="color-picker-item">
                      <label class="color-picker-label">页面背景</label>
                      <div class="color-picker-wrapper">
                        <el-color-picker 
                          v-model="customBgColor" 
                          show-alpha
                          @change="updateCustomBgColor"
                          placeholder="默认"
                        />
                      </div>
                    </div>
                  </div>
                </div>
              </div>
            </div>
          </div>


        </div>

        <!-- 右侧侧边栏 -->
        <div class="sidebar">
          <!-- 帮助信息 -->
          <div class="help-card">
            <h3 class="card-title">主题帮助</h3>
            <div class="help-content">
              <p class="help-text">
                <strong>主题色：</strong>选择您喜欢的主色调，应用于按钮、链接和高亮元素。
              </p>
              <p class="help-text">
                <strong>深色模式：</strong>在光线较暗的环境下保护眼睛，减少屏幕蓝光。
              </p>

              <div class="reset-section">
                <button class="btn btn-secondary" @click="resetTheme">
                  重置为默认设置
                </button>
              </div>
            </div>
          </div>
        </div>
      </div>
    </div>
  </div>
</template>

<script>
export default {
  name: 'SettingsView',
  data() {
    return {
      // 当前主题
      currentTheme: 'default',
      // 深色模式状态
      darkMode: false,

      // 自定义字体颜色
      customTextColor: {
        primary: '',
        secondary: ''
      },
      // 自定义背景色
      customBgColor: '',
      // 可用主题色
      themeColors: [
        {
          name: 'default',
          displayName: '默认紫蓝',
          primary: '#6C5CE7',
          primaryDark: '#5649C4',
          gradient: 'linear-gradient(135deg, #A8D8EA, #AA96DA)'
        },
        {
          name: 'blue',
          displayName: '海洋蓝',
          primary: '#0984E3',
          primaryDark: '#0652DD',
          gradient: 'linear-gradient(135deg, #74B9FF, #0984E3)'
        },
        {
          name: 'green',
          displayName: '森林绿',
          primary: '#00B894',
          primaryDark: '#00A085',
          gradient: 'linear-gradient(135deg, #55EFCB, #00B894)'
        },
        {
          name: 'pink',
          displayName: '樱花粉',
          primary: '#E84393',
          primaryDark: '#D63031',
          gradient: 'linear-gradient(135deg, #FD79A8, #E84393)'
        },
        {
          name: 'orange',
          displayName: '活力橙',
          primary: '#FD9644',
          primaryDark: '#FD7935',
          gradient: 'linear-gradient(135deg, #FECA57, #FD9644)'
        },
        {
          name: 'red',
          displayName: '热情红',
          primary: '#E74C3C',
          primaryDark: '#C0392B',
          gradient: 'linear-gradient(135deg, #FF7675, #E74C3C)'
        },
        {
          name: 'teal',
          displayName: '青绿色',
          primary: '#009688',
          primaryDark: '#00796B',
          gradient: 'linear-gradient(135deg, #4DB6AC, #009688)'
        },
        {
          name: 'indigo',
          displayName: '靛蓝色',
          primary: '#3F51B5',
          primaryDark: '#303F9F',
          gradient: 'linear-gradient(135deg, #7986CB, #3F51B5)'
        }
      ]
    };
  },
  mounted() {
    // 从localStorage加载用户主题设置
    this.loadThemeSettings();
  },
  methods: {
    // 加载主题设置
    loadThemeSettings() {
      const savedTheme = localStorage.getItem('theme') || 'default';
      const savedDarkMode = localStorage.getItem('darkMode') === 'true';
      
      // 安全地解析customTextColor，确保它是一个对象
      let savedCustomTextColor;
      try {
        savedCustomTextColor = JSON.parse(localStorage.getItem('customTextColor'));
        // 确保解析后是一个有效的对象
        if (typeof savedCustomTextColor !== 'object' || savedCustomTextColor === null) {
          savedCustomTextColor = { primary: '', secondary: '' };
        }
      } catch (error) {
        // 如果解析失败，使用默认值
        savedCustomTextColor = { primary: '', secondary: '' };
      }
      
      const savedCustomBgColor = localStorage.getItem('customBgColor') || '';
      
      this.currentTheme = savedTheme;
      this.darkMode = savedDarkMode;
      this.customTextColor = savedCustomTextColor;
      this.customBgColor = savedCustomBgColor;
      
      // 应用保存的主题设置
      this.applyTheme(savedTheme);
      this.applyDarkMode(savedDarkMode);
      this.applyCustomTextColor(savedCustomTextColor);
      this.applyCustomBgColor(savedCustomBgColor);
    },
    
    // 切换主题
    changeTheme(themeName) {
      this.currentTheme = themeName;
      this.applyTheme(themeName);
      localStorage.setItem('theme', themeName);
    },
    
    // 应用主题色
    applyTheme(themeName) {
      const theme = this.themeColors.find(t => t.name === themeName);
      if (!theme) return;
      
      const root = document.documentElement;
      root.style.setProperty('--color-primary', theme.primary);
      root.style.setProperty('--color-primary-dark', theme.primaryDark);
      root.style.setProperty('--gradient-primary', theme.gradient);
      root.style.setProperty('--gradient-secondary', `linear-gradient(135deg, rgba(168, 216, 234, 0.3), rgba(170, 150, 218, 0.2))`);
    },
    
    // 切换深色模式
    toggleDarkMode() {
      this.applyDarkMode(this.darkMode);
      localStorage.setItem('darkMode', this.darkMode);
    },
    
    // 应用深色模式
    applyDarkMode(isDark) {
      const root = document.documentElement;
      if (isDark) {
        root.classList.add('dark-mode');
      } else {
        root.classList.remove('dark-mode');
      }
      
      // 重新应用自定义字体颜色
      this.applyCustomTextColor(this.customTextColor);
    },
    
    // 更新自定义字体颜色
    updateCustomTextColor() {
      this.applyCustomTextColor(this.customTextColor);
      localStorage.setItem('customTextColor', JSON.stringify(this.customTextColor));
    },
    
    // 应用自定义字体颜色
    applyCustomTextColor(textColor) {
      const root = document.documentElement;
      
      // 如果有自定义颜色，则应用；否则重置为主题默认颜色
      if (textColor.primary) {
        root.style.setProperty('--color-text-primary', textColor.primary);
      } else {
        root.style.removeProperty('--color-text-primary');
      }
      
      if (textColor.secondary) {
        root.style.setProperty('--color-text-secondary', textColor.secondary);
      } else {
        root.style.removeProperty('--color-text-secondary');
      }
    },
    
    // 更新自定义背景色
    updateCustomBgColor() {
      this.applyCustomBgColor(this.customBgColor);
      localStorage.setItem('customBgColor', this.customBgColor);
    },
    
    // 应用自定义背景色
    applyCustomBgColor(bgColor) {
      const root = document.documentElement;
      
      // 如果有自定义颜色，则应用；否则重置为主题默认颜色
      if (bgColor) {
        root.style.setProperty('--color-bg-primary', bgColor);
      } else {
        root.style.removeProperty('--color-bg-primary');
      }
    },
    

    
    // 重置为默认主题
    resetTheme() {
      this.changeTheme('default');
      this.darkMode = false;
      this.customTextColor = { primary: '', secondary: '' };
      this.customBgColor = '';
      
      this.applyDarkMode(false);
      this.applyCustomTextColor(this.customTextColor);
      this.applyCustomBgColor('');
      
      localStorage.removeItem('theme');
      localStorage.removeItem('darkMode');
      localStorage.removeItem('customTextColor');
      localStorage.removeItem('customBgColor');
    }
  }
};
</script>

<style scoped>
.settings-view {
  min-height: 100vh;
  background-color: var(--color-bg-primary);
  color: var(--color-text-primary);
  padding-bottom: 80px;
}

.page-header {
  padding: 32px 20px;
  margin-bottom: 24px;
}

.header-content {
  max-width: 1200px;
  margin: 0 auto;
}

.title-section {
  text-align: center;
}

.page-title {
  font-size: 32px;
  font-weight: 700;
  color: var(--color-text-primary);
  margin-bottom: 8px;
  letter-spacing: -0.01em;
  line-height: 1.2;
}

.page-description {
  font-size: 16px;
  color: var(--color-text-secondary);
  max-width: 500px;
  margin: 0 auto;
  line-height: 1.5;
}

/* 响应式设计 */
@media (max-width: 768px) {
  .page-header {
    padding: 24px 20px;
  }
  
  .page-title {
    font-size: 24px;
  }
  
  .page-description {
    font-size: 14px;
  }
}

.content-section {
  max-width: 1200px;
  margin: 0 auto;
  padding: 0 20px;
}

.main-grid {
  display: grid;
  grid-template-columns: 1fr 320px;
  gap: 30px;
}

.main-content {
  display: flex;
  flex-direction: column;
  gap: 24px;
}

.settings-card {
  background: var(--color-bg-white);
  border: 1px solid var(--color-border);
  border-radius: 16px;
  padding: 32px;
  box-shadow: 0 4px 20px rgba(0, 0, 0, 0.08);
  transition: all 0.3s ease;
}

.settings-card:hover {
  box-shadow: 0 8px 30px rgba(0, 0, 0, 0.12);
  transform: translateY(-2px);
}

.card-title {
  font-size: 24px;
  font-weight: 700;
  margin-bottom: 28px;
  color: var(--color-text-primary);
  display: flex;
  align-items: center;
  gap: 12px;
}

.card-title::before {
  content: '';
  width: 4px;
  height: 24px;
  background: var(--color-primary);
  border-radius: 2px;
}

.theme-settings {
  display: flex;
  flex-direction: column;
  gap: 24px;
}

.setting-item {
  display: flex;
  flex-direction: column;
  gap: 16px;
  padding: 20px;
  background: var(--color-bg-light);
  border-radius: 16px;
  transition: all 0.3s ease;
}

.setting-item:hover {
  background: var(--color-bg-light-hover);
  box-shadow: 0 4px 12px rgba(0, 0, 0, 0.08);
}

.setting-label {
  font-size: 16px;
  font-weight: 600;
  color: var(--color-text-primary);
  display: flex;
  align-items: center;
  gap: 8px;
}

.setting-label::before {
  content: '';
  width: 6px;
  height: 6px;
  background: var(--color-primary);
  border-radius: 50%;
}

.theme-colors {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(130px, 1fr));
  gap: 20px;
}

.color-option {
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 12px;
  padding: 20px 16px;
  border-radius: 12px;
  cursor: pointer;
  transition: all 0.3s ease;
  border: 2px solid transparent;
  background: var(--color-bg-light);
}

.color-option:hover {
  transform: translateY(-3px);
  box-shadow: 0 6px 20px rgba(0, 0, 0, 0.12);
  border-color: rgba(var(--theme-color), 0.3);
}

.color-option.active {
  border-color: var(--theme-color);
  background-color: rgba(var(--theme-color), 0.08);
  box-shadow: 0 4px 16px rgba(var(--theme-color), 0.2);
}

.color-dot {
  width: 40px;
  height: 40px;
  border-radius: 50%;
  background-color: var(--theme-color);
  box-shadow: 0 4px 12px rgba(var(--theme-color), 0.3);
  transition: all 0.3s ease;
  position: relative;
}

.color-option:hover .color-dot {
  transform: scale(1.1);
  box-shadow: 0 6px 16px rgba(var(--theme-color), 0.4);
}

.color-option.active .color-dot {
  transform: scale(1.15);
  box-shadow: 0 8px 20px rgba(var(--theme-color), 0.5);
}

.color-dot::after {
  content: '';
  position: absolute;
  top: 50%;
  left: 50%;
  transform: translate(-50%, -50%);
  width: 12px;
  height: 12px;
  background: white;
  border-radius: 50%;
  opacity: 0.8;
}

.color-name {
  font-size: 14px;
  color: var(--color-text-secondary);
  font-weight: 600;
  text-align: center;
  transition: color 0.3s ease;
}

.color-option.active .color-name {
  color: var(--theme-color);
  font-weight: 700;
}

.toggle-switch {
  display: flex;
  align-items: center;
  padding: 12px 16px;
  background: var(--color-bg-light);
  border-radius: 12px;
  transition: all 0.3s ease;
}

.toggle-switch:hover {
  background: var(--color-bg-light-hover);
}

.slider-control {
  display: flex;
  align-items: center;
  gap: 16px;
  padding: 8px;
}

.slider-value {
  min-width: 40px;
  text-align: center;
  font-weight: 500;
  color: var(--color-text-secondary);
}

/* 字体颜色设置样式 */
.font-color-settings {
  padding: 12px 0;
}

.color-picker-group {
  display: flex;
  gap: 32px;
  flex-wrap: wrap;
}

.color-picker-item {
  display: flex;
  flex-direction: column;
  gap: 12px;
  flex: 1;
  min-width: 200px;
}

.color-picker-label {
  font-size: 14px;
  color: var(--color-text-secondary);
  font-weight: 500;
  padding: 0 16px;
}

.color-picker-wrapper {
  display: flex;
  align-items: center;
  gap: 12px;
  padding: 12px 16px;
  background: var(--color-bg-light);
  border-radius: 12px;
  transition: all 0.3s ease;
}

.color-picker-wrapper:hover {
  background: var(--color-bg-light-hover);
  box-shadow: 0 2px 8px rgba(0, 0, 0, 0.08);
}



.sidebar {
  display: flex;
  flex-direction: column;
  gap: 24px;
}

.help-card {
  background: var(--color-bg-white);
  border: 1px solid var(--color-border);
  border-radius: 16px;
  padding: 28px;
  box-shadow: 0 4px 20px rgba(0, 0, 0, 0.08);
  transition: all 0.3s ease;
}

.help-card:hover {
  box-shadow: 0 8px 30px rgba(0, 0, 0, 0.12);
  transform: translateY(-2px);
}

.help-content {
  display: flex;
  flex-direction: column;
  gap: 16px;
}

.help-text {
  font-size: 14px;
  line-height: 1.6;
  color: var(--color-text-secondary);
}

.help-text strong {
  color: var(--color-text-primary);
}

.reset-section {
  margin-top: 20px;
  padding-top: 20px;
  border-top: 1px solid var(--color-border);
}

.btn {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  padding: 12px 24px;
  border-radius: 12px;
  font-weight: 600;
  font-size: 14px;
  transition: all 0.3s ease;
  cursor: pointer;
  border: none;
  outline: none;
}

.btn-secondary {
  background: var(--color-bg-light);
  color: var(--color-text-primary);
  border: 1px solid var(--color-border);
}

.btn-secondary:hover {
  background: var(--color-bg-light-hover);
  color: var(--color-primary);
  border-color: var(--color-primary);
  box-shadow: 0 4px 12px rgba(var(--color-primary), 0.2);
  transform: translateY(-2px);
}

.btn-secondary:active {
  transform: translateY(0);
  box-shadow: 0 2px 8px rgba(var(--color-primary), 0.2);
}

/* 响应式设计 */
@media (max-width: 768px) {
  .main-grid {
    grid-template-columns: 1fr;
  }
  
  .theme-colors {
    grid-template-columns: repeat(auto-fill, minmax(100px, 1fr));
  }
  
  .page-title {
    font-size: 28px;
  }
}
</style>