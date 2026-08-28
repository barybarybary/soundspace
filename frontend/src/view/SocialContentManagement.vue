<template>
  <div class="social-content-management">
    <!-- 管理标签页 -->
    <div class="management-tabs">
      <el-tabs v-model="activeTab" @tab-click="handleTabChange">
        <el-tab-pane label="内容管理" name="content"></el-tab-pane>
        <el-tab-pane label="举报管理" name="reports"></el-tab-pane>
      </el-tabs>
    </div>

    <!-- 内容管理标签页 -->
    <div v-if="activeTab === 'content'" class="content-management">
      <!-- 内容管理部分保持不变 -->
      <div class="page-header">
        <h2>社交内容管理</h2>
      </div>

      <!-- 筛选部分 -->
      <div class="filter-section">
        <div class="filter-row">
          <el-input
            v-model="searchKeyword"
            placeholder="搜索内容、用户或话题"
            style="width: 300px;"
            prefix-icon="el-icon-search"
            clearable
            @keyup.enter="handleSearch"
          ></el-input>

          <el-select v-model="typeFilter" placeholder="内容类型" style="width: 150px; margin-left: 10px;">
            <el-option label="全部" value=""></el-option>
            <el-option label="文本帖子" value="text"></el-option>
            <el-option label="图片帖子" value="image"></el-option>
            <el-option label="音乐帖子" value="music"></el-option>
          </el-select>

          <div class="filter-actions">
            <el-button type="primary" @click="handleSearch" :loading="loading">
              搜索
            </el-button>
            <el-button @click="resetFilter" :disabled="loading">
              重置
            </el-button>
          </div>
        </div>
      </div>

      <!-- 批量操作提示 -->
      <div v-if="selectedIds.length > 0" class="batch-selection">
        <div class="batch-info">
          已选择 <span class="selected-count">{{ selectedIds.length }}</span> 项内容
        </div>
        <div class="batch-actions">
          <el-button size="small" type="success" @click="batchRecommend(true)">
            批量推荐
          </el-button>
          <el-button size="small" type="warning" @click="batchRecommend(false)">
            批量取消推荐
          </el-button>
          <el-button size="small" type="danger" @click="batchDelete">
            批量删除
          </el-button>
          <el-button size="small" type="text" @click="clearSelection">
            清空选择
          </el-button>
        </div>
      </div>

      <!-- 内容表格 -->
      <el-table 
        :data="contentList" 
        style="width: 100%" 
        border 
        v-loading="loading" 
        height="600"
        max-height="600"
        @selection-change="handleSelectionChange"
        ref="table"
      >
        <el-table-column type="selection" width="55" align="center"></el-table-column>
        <el-table-column type="index" label="序号" width="60" align="center"></el-table-column>
        <el-table-column label="内容类型" width="100" align="center">
          <template slot-scope="scope">
            <el-tag 
              :type="getContentTypeTag(scope.row)" 
              effect="plain"
            >
              {{ getContentTypeName(scope.row) }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column label="推荐状态" width="100" align="center">
          <template slot-scope="scope">
            <el-tag 
              v-if="scope.row.isRecommended" 
              type="success" 
              effect="dark"
              size="small"
            >
              已推荐
            </el-tag>
            <el-tag v-else type="info" size="small">未推荐</el-tag>
          </template>
        </el-table-column>

        <el-table-column label="内容" min-width="300">
          <template slot-scope="scope">
            <div class="content-preview">
              <div class="content-text" @click="handleView(scope.row)" style="cursor: pointer;">
                {{ scope.row.content }}
              </div>
              <div v-if="scope.row.topics && scope.row.topics.length > 0" class="content-topics">
                <el-tag 
                  v-for="(topic, index) in scope.row.topics.slice(0, 2)" 
                  :key="index" 
                  size="mini" 
                  type="info"
                  style="margin-right: 5px; margin-top: 5px;"
                >
                  #{{ topic }}
                </el-tag>
                <span v-if="scope.row.topics.length > 2" class="more-topics">
                  +{{ scope.row.topics.length - 2 }}
                </span>
              </div>
              <div v-if="scope.row.images && scope.row.images.length > 0" class="content-images">
                <img 
                  v-for="(img, index) in scope.row.images.slice(0, 3)" 
                  :key="index" 
                  :src="img" 
                  alt="图片"
                  class="content-image"
                  @click="previewImage(scope.row.images, index)"
                >
                <span v-if="scope.row.images.length > 3" class="image-count">
                  +{{ scope.row.images.length - 3 }}
                </span>
              </div>
              
              <!-- 歌曲内容 -->
              <div v-if="scope.row.songId" class="content-song">
                <div class="song-preview">
                  <img :src="scope.row.songCover || 'https://picsum.photos/60/60'" class="song-cover">
                  <div class="song-info">
                    <div class="song-name">{{ scope.row.songName }}</div>
                    <div class="song-artist">{{ scope.row.songArtist }}</div>
                  </div>
                </div>
              </div>
              
              <!-- 商品内容 -->
              <div v-if="scope.row.sharedProductId" class="content-product">
                <div class="product-preview">
                  <img :src="scope.row.sharedProductCover || 'https://picsum.photos/60/60'" class="product-cover">
                  <div class="product-info">
                    <div class="product-name">{{ scope.row.sharedProductName }}</div>
                    <div class="product-price">¥{{ scope.row.sharedProductPrice }}</div>
                  </div>
                </div>
              </div>
            </div>
          </template>
        </el-table-column>
        <el-table-column prop="userName" label="发布用户" width="120">
          <template slot-scope="scope">
            <div class="user-cell">
              <img :src="scope.row.userAvatar" alt="头像" class="user-avatar-small">
              <span>{{ scope.row.userName }}</span>
            </div>
          </template>
        </el-table-column>
        <el-table-column prop="createdAt" label="发布时间" width="180" align="center" sortable>
          <template slot-scope="scope">
            {{ formatDate(scope.row.createdAt) }}
          </template>
        </el-table-column>

        <el-table-column label="操作" width="160" align="center" fixed="right">
          <template slot-scope="scope">
            <el-button 
              size="mini" 
              type="primary"
              @click="handleView(scope.row)"
            >
              查看
            </el-button>
            
            <el-dropdown trigger="click">
              <el-button size="mini">
                更多操作 <i class="el-icon-arrow-down el-icon--right"></i>
              </el-button>
              <el-dropdown-menu slot="dropdown">
                <el-dropdown-item 
                  @click="toggleRecommend(scope.row, !scope.row.isRecommended)"
                  :disabled="scope.row.recommendLoading"
                >
                  {{ scope.row.isRecommended ? '取消推荐' : '推荐' }}
                </el-dropdown-item>

                <el-dropdown-item 
                  divided
                  @click="handleDelete(scope.row)"
                  :disabled="scope.row.deleteLoading"
                >
                  <span style="color: #f56c6c;">删除</span>
                </el-dropdown-item>
              </el-dropdown-menu>
            </el-dropdown>
          </template>
        </el-table-column>
      </el-table>

      <div class="pagination-container">
        <el-pagination
          :current-page="currentPage"
          :page-size="pageSize"
          :total="total"
          :page-sizes="[10, 20, 50, 100]"
          layout="total, sizes, prev, pager, next, jumper"
          @size-change="handleSizeChange"
          @current-change="handleCurrentChange"
          :disabled="loading"
        ></el-pagination>
      </div>

      <!-- 内容详情对话框 -->
      <el-dialog
        title="内容详情"
        :visible.sync="detailDialogVisible"
        width="800px"
        @close="currentContent = null"
      >
        <div v-if="currentContent" class="content-detail">
          <div class="user-info">
            <img :src="currentContent.userAvatar" alt="头像" class="user-avatar">
            <div class="user-detail">
              <div class="user-name">{{ currentContent.userName }}
                <el-tag v-if="currentContent.userType === 'admin'" size="mini" type="danger">管理员</el-tag>
              </div>
              <div class="post-info">
                <span class="post-time">{{ formatDate(currentContent.createdAt) }}</span>
                <span v-if="currentContent.location" class="post-location">
                  <i class="el-icon-location"></i>{{ currentContent.location }}
                </span>
              </div>
            </div>
            <div class="user-actions">
              <el-tag v-if="currentContent.isRecommended" type="success" effect="dark">已推荐</el-tag>
            </div>
          </div>
          
          <div class="content-body">
            <p class="content-text">{{ currentContent.content }}</p>
            
            <div v-if="currentContent.topics && currentContent.topics.length > 0" class="content-topics-detail">
              <span class="topic-label">话题：</span>
              <el-tag 
                v-for="(topic, index) in currentContent.topics" 
                :key="index" 
                size="small" 
                type="info"
                style="margin-right: 5px;"
              >
                #{{ topic }}
              </el-tag>
            </div>
            
            <div v-if="currentContent.images && currentContent.images.length > 0" class="detail-images">
              <el-row :gutter="10">
                <el-col 
                  v-for="(img, index) in currentContent.images" 
                  :key="index" 
                  :span="8"
                  style="margin-bottom: 10px;"
                >
                  <img 
                    :src="img" 
                    alt="图片" 
                    class="detail-image"
                    @click="previewImage(currentContent.images, index)"
                  >
                </el-col>
              </el-row>
            </div>
            
            <!-- 歌曲内容 -->
            <div v-if="currentContent.songId" class="detail-song">
              <div class="song-preview-card">
                <img :src="currentContent.songCover || 'https://picsum.photos/100/100'" class="song-cover-large">
                <div class="song-info-detail">
                  <div class="song-name-large">{{ currentContent.songName }}</div>
                  <div class="song-artist-large">{{ currentContent.songArtist }}</div>
                </div>
              </div>
            </div>
          </div>
          

          
          <div v-if="currentContent.recommendReason" class="recommend-section">
            <h4><i class="el-icon-star-on"></i> 推荐理由</h4>
            <div class="recommend-reason">{{ currentContent.recommendReason }}</div>
          </div>
        </div>
        
        <span slot="footer" class="dialog-footer">
          <el-button @click="detailDialogVisible = false">关闭</el-button>
          <el-button 
            v-if="currentContent && !currentContent.isRecommended"
            type="success" 
            @click="toggleRecommend(currentContent, true)"
          >
            推荐
          </el-button>
          <el-button 
            v-if="currentContent && currentContent.isRecommended"
            type="warning" 
            @click="toggleRecommend(currentContent, false)"
          >
            取消推荐
          </el-button>

        </span>
      </el-dialog>



      <!-- 批量操作确认对话框 -->
      <el-dialog
        title="批量操作确认"
        :visible.sync="batchDialogVisible"
        width="400px"
      >
        <div class="batch-dialog-content">
          <el-alert
            :title="batchTitle"
            :type="batchType"
            :description="batchDescription"
            show-icon
            :closable="false"
          ></el-alert>
          <div class="selected-count-info">
            共选择 {{ selectedIds.length }} 个内容
          </div>
        </div>
        
        <span slot="footer" class="dialog-footer">
          <el-button @click="batchDialogVisible = false">取消</el-button>
          <el-button :type="batchConfirmType" @click="confirmBatchAction" :loading="batchLoading">
            {{ batchConfirmText }}
          </el-button>
        </span>
      </el-dialog>

      <!-- 图片预览对话框 -->
      <el-dialog
        :visible.sync="imagePreviewVisible"
        width="80%"
        top="5vh"
        @close="previewImageUrl = ''"
      >
        <img :src="previewImageUrl" alt="预览" style="width: 100%; max-height: 70vh; object-fit: contain;">
      </el-dialog>
    </div>

    <!-- 举报管理标签页 -->
    <div v-if="activeTab === 'reports'" class="report-management">
      <!-- 举报统计 -->
      <div class="report-stats">
        <el-row :gutter="20">
          <el-col :span="6">
            <el-card class="stat-card">
              <div class="stat-title">总举报数</div>
              <div class="stat-value">{{ reportStats.total || 0 }}</div>
            </el-card>
          </el-col>
          <el-col :span="6">
            <el-card class="stat-card">
              <div class="stat-title">待处理举报</div>
              <div class="stat-value">{{ reportStats.pending || 0 }}</div>
            </el-card>
          </el-col>
          <el-col :span="6">
            <el-card class="stat-card">
              <div class="stat-title">今日举报</div>
              <div class="stat-value">{{ reportStats.today || 0 }}</div>
            </el-card>
          </el-col>
          <el-col :span="6">
            <el-card class="stat-card">
              <div class="stat-title">24小时内举报</div>
              <div class="stat-value">{{ reportStats.last24h || 0 }}</div>
            </el-card>
          </el-col>
        </el-row>
      </div>

      <!-- 举报筛选 -->
      <div class="report-filter">
        <el-form :inline="true" :model="reportFilter" class="filter-form">
          <el-form-item label="举报状态">
            <el-select v-model="reportFilter.status" placeholder="全部状态">
              <el-option label="全部" value=""></el-option>
              <el-option label="待处理" value="pending"></el-option>
              <el-option label="已处理" value="resolved"></el-option>
              <el-option label="已忽略" value="ignored"></el-option>
            </el-select>
          </el-form-item>
          <el-form-item label="举报类型">
            <el-select v-model="reportFilter.targetType" placeholder="全部类型">
              <el-option label="全部" value=""></el-option>
              <el-option label="帖子" value="post"></el-option>
              <el-option label="评论" value="comment"></el-option>
              <el-option label="用户" value="user"></el-option>
            </el-select>
          </el-form-item>
          <el-form-item label="举报原因">
            <el-select v-model="reportFilter.category" placeholder="全部原因">
              <el-option label="全部" value=""></el-option>
              <el-option label="垃圾广告" value="spam"></el-option>
              <el-option label="暴力内容" value="violence"></el-option>
              <el-option label="色情内容" value="pornography"></el-option>
              <el-option label="骚扰谩骂" value="harassment"></el-option>
              <el-option label="违法信息" value="illegal"></el-option>
              <el-option label="其他原因" value="other"></el-option>
            </el-select>
          </el-form-item>
          <el-form-item label="时间范围">
            <el-date-picker
              v-model="reportFilter.dateRange"
              type="daterange"
              range-separator="至"
              start-placeholder="开始日期"
              end-placeholder="结束日期"
              value-format="yyyy-MM-dd"
            ></el-date-picker>
          </el-form-item>
          <el-form-item>
            <el-button type="primary" @click="loadReports" :loading="reportLoading">
              搜索
            </el-button>
            <el-button @click="resetReportFilter">重置</el-button>
          </el-form-item>
        </el-form>
      </div>

      <!-- 批量操作举报 -->
      <div v-if="selectedReportIds.length > 0" class="batch-selection">
        <div class="batch-info">
          已选择 <span class="selected-count">{{ selectedReportIds.length }}</span> 个举报
        </div>
        <div class="batch-actions">
          <el-button size="small" type="danger" @click="batchResolveReports('delete_post')">
            批量删除内容
          </el-button>
          <el-button size="small" type="warning" @click="batchResolveReports('warn_user')">
            批量警告用户
          </el-button>
          <el-button size="small" @click="batchResolveReports('ignore')">
            批量忽略
          </el-button>
          <el-button size="small" type="text" @click="clearReportSelection">
            清空选择
          </el-button>
        </div>
      </div>

      <!-- 举报列表 -->
      <el-table 
        :data="reportList" 
        style="width: 100%" 
        border 
        v-loading="reportLoading"
        max-height="600"
        @selection-change="handleReportSelectionChange"
      >
        <el-table-column type="selection" width="55" align="center"></el-table-column>
        <el-table-column type="index" label="序号" width="60" align="center"></el-table-column>
        <el-table-column label="举报人" width="120" align="center">
          <template slot-scope="scope">
            <div class="reporter-info">
              <img :src="scope.row.userAvatar" alt="头像" class="reporter-avatar">
              <span>{{ scope.row.userName }}</span>
            </div>
          </template>
        </el-table-column>
        <el-table-column label="举报类型" width="100" align="center">
          <template slot-scope="scope">
            <el-tag :type="getReportTypeTag(scope.row.targetType)" size="small">
              {{ getReportTypeText(scope.row.targetType) }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column label="举报原因" width="120" align="center">
          <template slot-scope="scope">
            <el-tag :type="getCategoryTag(scope.row.category)" size="small">
              {{ getCategoryText(scope.row.category) }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column label="举报目标" min-width="150">
          <template slot-scope="scope">
            <div class="target-info">
              <div v-if="scope.row.targetType === 'post'" class="target-content">
                <div class="content-preview">
                  {{ scope.row.targetContent || '帖子内容' }}
                </div>
                <div class="target-meta">
                  <span>ID: {{ scope.row.targetId }}</span>
                </div>
              </div>
              <div v-else-if="scope.row.targetType === 'comment'" class="target-content">
                <div class="content-preview">
                  {{ scope.row.targetContent || '评论内容' }}
                </div>
                <div class="target-meta">
                  <span>ID: {{ scope.row.targetId }}</span>
                </div>
              </div>
              <div v-else class="target-content">
                <div class="content-preview" v-if="scope.row.targetContent">
                  {{ scope.row.targetContent }}
                </div>
                <div class="target-meta">
                  <span>用户ID: {{ scope.row.targetId }}</span>
                </div>
              </div>
            </div>
          </template>
        </el-table-column>
        <el-table-column label="举报理由" min-width="200">
          <template slot-scope="scope">
            <div class="report-reason">
              <div class="reason-text">{{ scope.row.reason }}</div>
              <div class="reason-meta">
                <el-tag 
                  :type="getStatusTag(scope.row.status)"
                  size="mini"
                >
                  {{ getStatusText(scope.row.status) }}
                </el-tag>
              </div>
            </div>
          </template>
        </el-table-column>
        <el-table-column label="举报时间" width="180" align="center">
          <template slot-scope="scope">
            {{ formatDate(scope.row.createdAt) }}
          </template>
        </el-table-column>
        <el-table-column label="操作" width="200" align="center" fixed="right">
          <template slot-scope="scope">
            <el-button 
              size="mini" 
              type="primary"
              @click="viewReportDetail(scope.row)"
            >
              查看详情
            </el-button>
            
            <el-button 
              v-if="scope.row.status === 'pending'"
              size="mini" 
              type="success"
              @click="openResolveDialog(scope.row)"
              :loading="scope.row.resolving"
            >
              处理
            </el-button>
          </template>
        </el-table-column>
      </el-table>

      <div class="pagination-container">
        <el-pagination
          :current-page="reportPage"
          :page-size="reportPageSize"
          :total="reportTotal"
          :page-sizes="[10, 20, 50, 100]"
          layout="total, sizes, prev, pager, next, jumper"
          @size-change="handleReportSizeChange"
          @current-change="handleReportCurrentChange"
          :disabled="reportLoading"
        ></el-pagination>
      </div>
    </div>

    <!-- 举报详情对话框 -->
    <el-dialog
      title="举报详情"
      :visible.sync="reportDetailDialogVisible"
      width="800px"
    >
      <div v-if="currentReport" class="report-detail">
        <div class="section">
          <h3 class="section-title">举报信息</h3>
          <el-descriptions :column="2" border>
            <el-descriptions-item label="举报人">
              <div class="user-cell">
                <img :src="currentReport.userAvatar" alt="头像" class="user-avatar-small">
                <span>{{ currentReport.userName }}</span>
              </div>
            </el-descriptions-item>
            <el-descriptions-item label="举报类型">
              <el-tag :type="getReportTypeTag(currentReport.targetType)" size="small">
                {{ getReportTypeText(currentReport.targetType) }}
              </el-tag>
            </el-descriptions-item>
            <el-descriptions-item label="举报原因">
              <el-tag :type="getCategoryTag(currentReport.category)" size="small">
                {{ getCategoryText(currentReport.category) }}
              </el-tag>
            </el-descriptions-item>
            <el-descriptions-item label="目标ID">
              {{ currentReport.targetId }}
            </el-descriptions-item>
            <el-descriptions-item label="举报时间">
              {{ formatDate(currentReport.createdAt) }}
            </el-descriptions-item>
            <el-descriptions-item label="处理状态">
              <el-tag 
                :type="getStatusTag(currentReport.status)"
                size="small"
              >
                {{ getStatusText(currentReport.status) }}
              </el-tag>
            </el-descriptions-item>
            <el-descriptions-item label="最后更新时间">
              {{ formatDate(currentReport.updatedAt) }}
            </el-descriptions-item>
            <el-descriptions-item v-if="currentReport.handleAction" label="处理动作">
              {{ getActionText(currentReport.handleAction) }}
            </el-descriptions-item>
            <el-descriptions-item v-if="currentReport.adminName" label="处理人">
              {{ currentReport.adminName }}
            </el-descriptions-item>
            <el-descriptions-item v-if="currentReport.handleRemark" label="处理备注" :span="2">
              {{ currentReport.handleRemark }}
            </el-descriptions-item>
            <el-descriptions-item v-if="currentReport.handledAt" label="处理时间">
              {{ formatDate(currentReport.handledAt) }}
            </el-descriptions-item>
          </el-descriptions>
        </div>

        <div class="section">
          <h3 class="section-title">举报理由</h3>
          <div class="reason-content">
            {{ currentReport.reason }}
          </div>
        </div>

        <div v-if="currentReport.targetType === 'post'" class="section">
          <h3 class="section-title">被举报帖子</h3>
          <div class="reported-content">
            <div class="post-preview">
              <p>帖子ID: {{ currentReport.targetId }}</p>
              <el-button 
                type="text"
                @click="viewPostDetail(currentReport.targetId)"
              >
                查看帖子详情
              </el-button>
            </div>
          </div>
        </div>

        <div v-if="currentReport.targetType === 'comment'" class="section">
          <h3 class="section-title">被举报评论</h3>
          <div class="reported-content">
            <div class="comment-preview">
              <p>评论ID: {{ currentReport.targetId }}</p>
              <!-- 可以显示评论内容 -->
            </div>
          </div>
        </div>

        <div v-if="currentReport.targetType === 'user'" class="section">
          <h3 class="section-title">被举报用户</h3>
          <div class="reported-content">
            <div class="user-preview">
              <p v-if="currentReport.targetContent">
                {{ currentReport.targetContent }}
              </p>
              <p>用户ID: {{ currentReport.targetId }}</p>
              <el-button 
                type="text"
                @click="viewUserDetail(currentReport.targetId)"
              >
                查看用户详情
              </el-button>
            </div>
          </div>
        </div>
      </div>

      <span slot="footer" class="dialog-footer">
        <el-button @click="reportDetailDialogVisible = false">关闭</el-button>
        <el-button 
          v-if="currentReport && currentReport.status === 'pending'"
          type="success" 
          @click="openResolveDialog(currentReport)"
        >
          处理举报
        </el-button>
      </span>
    </el-dialog>

    <!-- 处理举报对话框（修改后：增加封禁用户选项和封禁天数输入） -->
    <el-dialog
      title="处理举报"
      :visible.sync="resolveDialogVisible"
      width="500px"
      :close-on-click-modal="false"
      @close="resetResolveForm"
    >
      <div v-if="currentReport" class="resolve-dialog-content">
        <el-form :model="resolveForm" :rules="resolveRules" ref="resolveForm" label-width="100px">
          <el-form-item label="举报ID">
            <el-input v-model="resolveForm.reportId" disabled></el-input>
          </el-form-item>
          <el-form-item label="举报类型">
            <el-input 
              :value="getReportTypeText(currentReport.targetType)" 
              disabled
            ></el-input>
          </el-form-item>
          <el-form-item label="举报原因">
            <el-input 
              :value="getCategoryText(currentReport.category)" 
              disabled
            ></el-input>
          </el-form-item>
          <el-form-item label="目标ID">
            <el-input v-model="currentReport.targetId" disabled></el-input>
          </el-form-item>
          <el-form-item label="处理动作" prop="action" required>
            <el-select 
              v-model="resolveForm.action" 
              placeholder="请选择处理动作"
              style="width: 100%;"
            >
              <el-option label="删除内容" value="delete_post"></el-option>
              <el-option label="警告用户" value="warn_user"></el-option>
              <el-option label="封禁用户" value="ban_user"></el-option>   <!-- 新增 -->
              <el-option label="忽略举报" value="ignore"></el-option>
            </el-select>
            <div class="action-tips">
              <p v-if="resolveForm.action === 'delete_post'">
                <i class="el-icon-warning"></i> 将删除被举报的内容
              </p>
              <p v-if="resolveForm.action === 'warn_user'">
                <i class="el-icon-warning"></i> 将向用户发送警告通知
              </p>
              <p v-if="resolveForm.action === 'ban_user'">
                <i class="el-icon-warning"></i> 将封禁该用户，请填写下方封禁天数
              </p>
              <p v-if="resolveForm.action === 'ignore'">
                <i class="el-icon-warning"></i> 将忽略此举报，不做任何处理
              </p>
            </div>
          </el-form-item>

          <!-- 新增：封禁天数输入框，仅当选择封禁用户时显示 -->
          <el-form-item label="封禁天数" prop="banDays" v-if="resolveForm.action === 'ban_user'">
            <el-input-number
              v-model="resolveForm.banDays"
              :min="0"
              :max="9999"
              :step="1"
              placeholder="留空或0表示永久封禁"
              style="width: 100%;"
            ></el-input-number>
            <span class="tip-text" style="color: #909399; font-size: 12px; margin-left: 8px;">
              不填或0表示永久封禁
            </span>
          </el-form-item>

          <el-form-item label="处理备注" prop="remark" required>
            <el-input
              v-model="resolveForm.remark"
              type="textarea"
              :rows="3"
              placeholder="请输入处理备注（至少5个字符）"
              maxlength="500"
              show-word-limit
            ></el-input>
          </el-form-item>
        </el-form>
      </div>
      
      <span slot="footer" class="dialog-footer">
        <el-button @click="resolveDialogVisible = false">取消</el-button>
        <el-button 
          type="primary" 
          @click="confirmResolveReport"
          :loading="resolving"
        >
          确认处理
        </el-button>
      </span>
    </el-dialog>
  </div>
</template>

<script>
import { format } from 'date-fns'

export default {
  name: 'SocialContentManagement',
  data() {
    return {
      // 标签页控制
      activeTab: 'content',
      
      // 内容管理相关数据
      searchKeyword: '',
      typeFilter: '',

      timeRange: '',
      sortBy: 'createdAt',
      sortOrder: 'desc',
      currentPage: 1,
      pageSize: 20,
      total: 0,
      loading: false,
      detailDialogVisible: false,

      batchDialogVisible: false,
      imagePreviewVisible: false,
      currentContent: null,
      previewImageUrl: '',
      contentList: [],
      selectedIds: [],



      batchAction: '',
      batchTitle: '',
      batchDescription: '',
      batchType: 'info',
      batchConfirmType: 'primary',
      batchConfirmText: '确定',
      batchLoading: false,
      hasPermission: true,

      // 举报管理相关数据
      reportStats: {
        total: 0,
        pending: 0,
        resolved: 0,
        today: 0,
        last24h: 0
      },
      reportList: [],
      reportFilter: {
        status: '',
        targetType: '',
        category: '',
        dateRange: []
      },
      reportPage: 1,
      reportPageSize: 20,
      reportTotal: 0,
      reportLoading: false,
      reportDetailDialogVisible: false,
      resolveDialogVisible: false,
      currentReport: null,
      selectedReportIds: [],
      
      // 处理举报表单（新增banDays字段）
      resolveForm: {
        reportId: '',
        action: 'delete_post',
        remark: '',
        banDays: null   // 新增，默认为null表示永久
      },
      resolving: false,
      
      // 表单验证规则（可选添加banDays验证，但此处不强制）
      resolveRules: {
        action: [
          { required: true, message: '请选择处理动作', trigger: 'change' }
        ],
        remark: [
          { required: true, message: '请输入处理备注', trigger: 'blur' },
          { min: 5, message: '备注至少5个字符', trigger: 'blur' }
        ]
        // banDays 的验证可根据需要添加，此处简化
      }
    };
  },
  computed: {
    userId() {
      const userId = localStorage.getItem('userId');
      return userId || '1';
    }
  },
  mounted() {
    // 从URL参数中获取tab值
    const tab = this.$route.query.tab;
    if (tab === 'reports') {
      this.activeTab = 'reports';
      this.loadReportStats();
      this.loadReports();
    } else {
      this.activeTab = 'content';
      this.loadContents();

    }
  },
  methods: {
    // ================ 内容管理相关方法 ================
    async loadContents() {
      this.loading = true;
      try {
        const params = {
          page: this.currentPage - 1,
          size: this.pageSize,
          keyword: this.searchKeyword || undefined,
          type: this.typeFilter || undefined,

          timeRange: this.timeRange || undefined,
          sortBy: this.sortBy,
          sortOrder: this.sortOrder
        };
        
        const response = await this.$axios.get('/api/admin/posts/all', {
          params,
          headers: {
            userid: this.userId
          }
        });
        
        if (response.data.success) {
          const pageData = response.data.data;
          this.contentList = pageData.content.map(post => ({
            ...post,
            recommendLoading: false,
            deleteLoading: false,
            topics: post.topics || [],
            images: post.images || [],
            songId: post.songId || post.song_id || null,
            songName: post.songName || post.song_name || '',
            songArtist: post.songArtist || post.song_artist || '',
            songCover: post.songCover || post.song_cover || ''
          }));
          this.total = pageData.totalElements;
          this.hasPermission = true;
        } else {
          this.$message.error(response.data.message || '获取数据失败');
        }
      } catch (error) {
        console.error('获取帖子列表失败:', error);
        
        if (error.response?.status === 403) {
          this.hasPermission = false;
          this.$message.error('您没有权限访问此页面');
          setTimeout(() => {
            if (this.$route.path !== '/403') {
              this.$router.push('/403');
            }
          }, 1500);
        } else {
          this.$message.error('获取数据失败，请检查网络连接');
        }
      } finally {
        this.loading = false;
      }
    },
    
    // 获取内容类型标签
    getContentTypeTag(row) {
      if (row.songId) return 'success';
      if (row.sharedProductId) return 'danger';
      if (row.images && row.images.length > 0) return 'warning';
      return 'primary';
    },
    
    // 获取内容类型名称
    getContentTypeName(row) {
      if (row.songId) return '音乐帖子';
      if (row.sharedProductId) return '商品帖子';
      if (row.images && row.images.length > 0) return '图片帖子';
      return '文本帖子';
    },
    

    

    
    async toggleRecommend(post, recommend) {
      this.$set(post, 'recommendLoading', true);
      try {
        const response = await this.$axios.post(
          `/api/admin/posts/${post.id}/recommend`,
          {
            recommended: recommend,
            reason: '管理员操作'
          },
          {
            headers: {
              userid: this.userId
            }
          }
        );
        
        if (response.data.success) {
          this.$message.success(recommend ? '推荐成功' : '取消推荐成功');
          post.isRecommended = recommend;
          
          if (this.currentContent && this.currentContent.id === post.id) {
            this.currentContent.isRecommended = recommend;
          }
        } else {
          this.$message.error(response.data.message || '操作失败');
        }
      } catch (error) {
        console.error('推荐操作失败:', error);
        
        if (error.response?.status === 403) {
          this.$message.error('权限不足，无法进行推荐操作');
        } else {
          this.$message.error('操作失败，请检查网络连接');
        }
      } finally {
        this.$set(post, 'recommendLoading', false);
      }
    },
    
    async deletePost(post) {
      this.$set(post, 'deleteLoading', true);
      try {
        const response = await this.$axios.delete(`/api/posts/${post.id}`, {
          headers: {
            userid: this.userId
          }
        });
        
        if (response.data.success) {
          this.$message.success('删除成功');
          const index = this.contentList.findIndex(item => item.id === post.id);
          if (index !== -1) {
            this.contentList.splice(index, 1);
          }
          this.total--;

        } else {
          this.$message.error(response.data.message || '删除失败');
        }
      } catch (error) {
        console.error('删除帖子失败:', error);
        
        if (error.response?.status === 403) {
          this.$message.error('权限不足，无法删除帖子');
        } else {
          this.$message.error('删除失败，请检查网络连接');
        }
      } finally {
        this.$set(post, 'deleteLoading', false);
      }
    },
    
    batchRecommend(recommend) {
      this.batchAction = recommend ? 'recommend' : 'unrecommend';
      this.batchTitle = recommend ? '批量推荐' : '批量取消推荐';
      this.batchDescription = recommend 
        ? '确认要将选中的帖子设置为推荐状态吗？推荐后帖子将获得额外热度加成。'
        : '确认要取消选中帖子的推荐状态吗？';
      this.batchType = recommend ? 'success' : 'warning';
      this.batchConfirmType = recommend ? 'success' : 'warning';
      this.batchConfirmText = recommend ? '确认推荐' : '确认取消';
      this.batchDialogVisible = true;
    },
    
    batchDelete() {
      this.batchAction = 'delete';
      this.batchTitle = '批量删除';
      this.batchDescription = '确认要删除选中的帖子吗？此操作不可恢复，请谨慎操作。';
      this.batchType = 'error';
      this.batchConfirmType = 'error';
      this.batchConfirmText = '确认删除';
      this.batchDialogVisible = true;
    },
    
    async confirmBatchAction() {
      this.batchLoading = true;
      try {
        if (this.batchAction === 'delete') {
          for (const postId of this.selectedIds) {
            const post = this.contentList.find(item => item.id === postId);
            if (post) {
              await this.deletePost(post);
            }
          }
        } else if (this.batchAction === 'recommend' || this.batchAction === 'unrecommend') {
          const recommend = this.batchAction === 'recommend';
          for (const postId of this.selectedIds) {
            const post = this.contentList.find(item => item.id === postId);
            if (post && post.isRecommended !== recommend) {
              await this.toggleRecommend(post, recommend);
            }
          }
        }
        
        this.$message.success('批量操作完成');
        this.clearSelection();
      } catch (error) {
        console.error('批量操作失败:', error);
        this.$message.error('批量操作失败');
      } finally {
        this.batchLoading = false;
        this.batchDialogVisible = false;
      }
    },
    
    handleSelectionChange(selection) {
      this.selectedIds = selection.map(item => item.id);
    },
    
    clearSelection() {
      this.selectedIds = [];
      this.$refs.table?.clearSelection();
    },
    
    formatDate(date) {
      if (!date) return '';
      try {
        return format(new Date(date), 'yyyy-MM-dd HH:mm:ss');
      } catch (error) {
        return date;
      }
    },
    

    
    handleSearch() {
      this.currentPage = 1;
      this.loadContents();
    },
    
    resetFilter() {
      this.searchKeyword = '';
      this.typeFilter = '';
      this.hotScoreRange = '';
      this.timeRange = '';
      this.sortBy = 'createdAt';
      this.sortOrder = 'desc';
      this.currentPage = 1;
      this.loadContents();
    },
    
    handleView(content) {
      this.currentContent = content;
      this.detailDialogVisible = true;
    },
    

    

    

    
    handleDelete(post) {
      this.$confirm(`确定删除这条内容吗？`, '删除确认', {
        confirmButtonText: '确定',
        cancelButtonText: '取消',
        type: 'error'
      }).then(() => {
        this.deletePost(post);
      }).catch(() => {});
    },
    
    previewImage(images, index) {
      this.previewImageUrl = images[index];
      this.imagePreviewVisible = true;
    },
    
    handleSizeChange(newSize) {
      this.pageSize = newSize;
      this.currentPage = 1;
      this.loadContents();
    },
    
    handleCurrentChange(newPage) {
      this.currentPage = newPage;
      this.loadContents();
    },

    // ================ 举报管理相关方法 ================
    
    handleTabChange(tab) {
      this.activeTab = tab.name;
      if (tab.name === 'reports') {
        this.loadReportStats();
        this.loadReports();
      }
    },
    
    // 加载举报统计
    async loadReportStats() {
      try {
        const response = await this.$axios.get('/api/reports/stats', {
          headers: {
            userid: this.userId
          }
        });
        
        if (response.data.success) {
          this.reportStats = response.data.data;
        }
      } catch (error) {
        console.error('获取举报统计失败:', error);
        this.$message.error('获取举报统计失败');
      }
    },
    
    // 加载举报列表
    async loadReports() {
      this.reportLoading = true;
      try {
        const params = {
          page: this.reportPage - 1,
          size: this.reportPageSize
        };
        
        // 根据筛选条件添加参数
        if (this.reportFilter.status) {
          params.status = this.reportFilter.status;
        }
        
        if (this.reportFilter.targetType) {
          params.targetType = this.reportFilter.targetType;
        }
        
        if (this.reportFilter.category) {
          params.category = this.reportFilter.category;
        }
        
        if (this.reportFilter.dateRange && this.reportFilter.dateRange.length === 2) {
          params.startDate = this.reportFilter.dateRange[0];
          params.endDate = this.reportFilter.dateRange[1];
        }
        
        // 清理空参数
        Object.keys(params).forEach(key => {
          if (params[key] === undefined || params[key] === null || params[key] === '') {
            delete params[key];
          }
        });
        
        console.log('加载举报列表参数:', params);
        
        const response = await this.$axios.get('/api/reports/list', {
          params,
          headers: {
            userid: this.userId
          }
        });
        
        if (response.data.success) {
          this.reportList = response.data.data || [];
          this.reportTotal = response.data.total || 0;
          
          // 为每个举报项添加处理状态
          this.reportList.forEach(report => {
            this.$set(report, 'resolving', false);
          });
        } else {
          this.$message.error(response.data.message || '获取举报列表失败');
          this.reportList = [];
          this.reportTotal = 0;
        }
      } catch (error) {
        console.error('获取举报列表失败:', error);
        
        if (error.response) {
          switch (error.response.status) {
            case 401:
              this.$message.error('登录已过期，请重新登录');
              break;
            case 403:
              this.$message.error('权限不足，无法访问举报管理');
              this.activeTab = 'content';
              break;
            default:
              this.$message.error(`获取举报列表失败: ${error.response.data?.message || '服务器错误'}`);
          }
        } else if (error.request) {
          this.$message.error('网络错误，请检查网络连接');
        } else {
          this.$message.error('请求失败，请重试');
        }
        
        this.reportList = [];
        this.reportTotal = 0;
      } finally {
        this.reportLoading = false;
      }
    },
    
    // 查看举报详情
    async viewReportDetail(report) {
      try {
        const response = await this.$axios.get(`/api/reports/${report.id}`, {
          headers: {
            userid: this.userId
          }
        });
        
        if (response.data.success) {
          this.currentReport = response.data.data;
          this.reportDetailDialogVisible = true;
        } else {
          this.$message.error('获取举报详情失败');
        }
      } catch (error) {
        console.error('获取举报详情失败:', error);
        this.$message.error('获取举报详情失败');
      }
    },
    
    // 打开处理举报对话框
    openResolveDialog(report) {
      this.currentReport = report;
      this.resolveForm = {
        reportId: report.id,
        action: 'delete_post',
        remark: '',
        banDays: null   // 新增：重置为null
      };
      this.resolveDialogVisible = true;
    },
    
    // 确认处理举报（修改：根据action传递banDays）
    async confirmResolveReport() {
      this.$refs.resolveForm.validate(async (valid) => {
        if (!valid) {
          return;
        }
        
        this.resolving = true;
        try {
          // 构造请求体
          const requestData = {
            action: this.resolveForm.action,
            remark: this.resolveForm.remark
          };
          // 如果动作是封禁用户，添加banDays字段（null或0表示永久）
          if (this.resolveForm.action === 'ban_user') {
            requestData.banDays = this.resolveForm.banDays; // 可能为null或0
          }

          // 首先标记当前举报正在处理
          if (this.currentReport) {
            this.currentReport.resolving = true;
          }
          
          const response = await this.$axios.post(
            `/api/reports/${this.resolveForm.reportId}/resolve`,
            requestData,
            {
              headers: {
                userid: this.userId
              }
            }
          );
          
          if (response.data.success) {
            this.$message.success('处理成功');
            this.resolveDialogVisible = false;
            
            // 刷新举报列表和统计
            await Promise.all([
              this.loadReports(),
              this.loadReportStats()
            ]);
            
            // 如果举报详情对话框打开着，也更新
            if (this.currentReport && this.reportDetailDialogVisible) {
              // 重新加载当前举报详情
              await this.viewReportDetail(this.currentReport);
            }
          } else {
            this.$message.error(response.data.message || '处理失败');
          }
        } catch (error) {
          console.error('处理举报失败:', error);
          
          if (error.response) {
            switch (error.response.status) {
              case 400:
                this.$message.error('请求参数错误: ' + (error.response.data?.message || ''));
                break;
              case 404:
                this.$message.error('举报不存在或已被处理');
                this.loadReports(); // 重新加载列表
                break;
              default:
                this.$message.error(`处理失败: ${error.response.data?.message || '服务器错误'}`);
            }
          } else {
            this.$message.error('处理失败，请检查网络连接');
          }
        } finally {
          this.resolving = false;
          if (this.currentReport) {
            this.currentReport.resolving = false;
          }
        }
      });
    },
    
    // 批量处理举报
    batchResolveReports(action) {
      if (this.selectedReportIds.length === 0) {
        this.$message.warning('请先选择要处理的举报');
        return;
      }
      
      const actionText = {
        'delete_post': '删除内容',
        'warn_user': '警告用户',
        'ignore': '忽略'
      }[action] || '处理';
      
      this.$confirm(`确认要批量${actionText}选中的${this.selectedReportIds.length}个举报吗？`, '批量操作确认', {
        confirmButtonText: '确定',
        cancelButtonText: '取消',
        type: 'warning'
      }).then(async () => {
        try {
          // 批量处理不支持封禁（因为需要每个举报单独指定天数），这里只保留原有动作
          const promises = this.selectedReportIds.map(reportId => 
            this.$axios.post(`/api/reports/${reportId}/resolve`, {
              action: action,
              remark: '批量处理'
            }, { headers: { userid: this.userId } })
          );
          
          await Promise.all(promises);
          this.$message.success('批量处理成功');
          this.loadReports();
          this.selectedReportIds = [];
        } catch (error) {
          console.error('批量处理失败:', error);
          this.$message.error('批量处理失败');
        }
      });
    },
    
    // 处理举报 - 兼容原来的方法
    async handleReport(report, action) {
      if (action === 'resolve') {
        this.openResolveDialog(report);
      } else if (action === 'delete') {
        this.$confirm('确认删除此举报记录？', '警告', {
          confirmButtonText: '删除',
          cancelButtonText: '取消',
          type: 'error'
        }).then(() => {
          // 这里调用删除举报的接口
          this.$message.success('删除成功');
          this.loadReports();
          this.reportDetailDialogVisible = false;
        });
      }
    },
    
    // 举报选择变化
    handleReportSelectionChange(selection) {
      this.selectedReportIds = selection.map(item => item.id);
    },
    
    // 清空举报选择
    clearReportSelection() {
      this.selectedReportIds = [];
    },
    
    // 重置处理表单
    resetResolveForm() {
      this.resolveForm = {
        reportId: '',
        action: 'delete_post',
        remark: '',
        banDays: null
      };
      if (this.$refs.resolveForm) {
        this.$refs.resolveForm.clearValidate();
      }
    },
    
    // 获取举报类型文本
    getReportTypeText(type) {
      const typeMap = {
        'post': '帖子',
        'comment': '评论',
        'user': '用户'
      };
      return typeMap[type] || type;
    },
    
    // 获取举报类型标签样式
    getReportTypeTag(type) {
      const tagMap = {
        'post': 'primary',
        'comment': 'info',
        'user': 'warning'
      };
      return tagMap[type] || 'default';
    },
    
    // 获取举报原因文本
    getCategoryText(category) {
      const categoryMap = {
        'spam': '垃圾广告',
        'violence': '暴力内容',
        'pornography': '色情内容',
        'harassment': '骚扰谩骂',
        'illegal': '违法信息',
        'other': '其他原因'
      };
      return categoryMap[category] || category;
    },
    
    // 获取举报原因标签样式
    getCategoryTag(category) {
      const tagMap = {
        'spam': 'info',
        'violence': 'danger',
        'pornography': 'danger',
        'harassment': 'warning',
        'illegal': 'danger',
        'other': ''
      };
      return tagMap[category] || 'default';
    },
    
    // 获取状态文本
    getStatusText(status) {
      const statusMap = {
        'pending': '待处理',
        'resolved': '已处理',
        'ignored': '已忽略'
      };
      return statusMap[status] || status;
    },
    
    // 获取状态标签样式
    getStatusTag(status) {
      const tagMap = {
        'pending': 'warning',
        'resolved': 'success',
        'ignored': 'info'
      };
      return tagMap[status] || 'default';
    },
    
    // 获取处理动作文本
    getActionText(action) {
      const actionMap = {
        'delete_post': '删除内容',
        'warn_user': '警告用户',
        'ban_user': '封禁用户',
        'ignore': '忽略举报'
      };
      return actionMap[action] || action;
    },
    
    // 查看帖子详情
    viewPostDetail(postId) {
      this.$message.info(`查看帖子 ${postId} 的详情`);
      // 可以在这里跳转到帖子详情页
    },
    
    // 查看用户详情
    viewUserDetail(userId) {
      // 跳转到用户管理页面并携带用户ID参数
      this.$router.push({ path: '/admin/users', query: { userId: userId } });
      // 或者打开新标签页查看用户详情
      // window.open(`/admin/user/${userId}`, '_blank');
    },
    
    // 重置举报筛选
    resetReportFilter() {
      this.reportFilter = {
        status: '',
        targetType: '',
        category: '',
        dateRange: []
      };
      this.reportPage = 1;
      this.loadReports();
    },
    
    // 举报列表分页大小变化
    handleReportSizeChange(newSize) {
      this.reportPageSize = newSize;
      this.reportPage = 1;
      this.loadReports();
    },
    
    // 举报列表页码变化
    handleReportCurrentChange(newPage) {
      this.reportPage = newPage;
      this.loadReports();
    }
  }
};
</script>

<style scoped>
/* 原有样式保持不变 */
.social-content-management {
  padding: 24px;
  background: #f5f7fa;
  min-height: calc(100vh - 64px);
}

/* 管理标签页样式 */
.management-tabs {
  margin-bottom: 24px;
  background: #ffffff;
  border-radius: 8px;
  padding: 0 20px;
  box-shadow: 0 2px 8px rgba(0, 0, 0, 0.1);
}

::v-deep .el-tabs__nav-wrap::after {
  height: 1px;
  background-color: #ebeef5;
}

::v-deep .el-tabs__item {
  font-size: 16px;
  font-weight: 500;
}

::v-deep .el-tabs__item.is-active {
  color: #409eff;
}

::v-deep .el-tabs__active-bar {
  background-color: #409eff;
}

/* 内容管理样式 */
.content-management {
  background: #ffffff;
  border-radius: 8px;
  padding: 20px;
  box-shadow: 0 2px 8px rgba(0, 0, 0, 0.1);
}

.page-header {
  margin-bottom: 24px;
  display: flex;
  justify-content: space-between;
  align-items: center;
  flex-wrap: wrap;
  gap: 16px;
}

.page-header h2 {
  margin: 0;
  color: #303133;
  font-size: 24px;
  font-weight: 600;
}

.stats-summary {
  display: flex;
  gap: 24px;
  flex-wrap: wrap;
}

.stat-item {
  display: flex;
  align-items: center;
  gap: 6px;
  padding: 8px 16px;
  background: white;
  border-radius: 6px;
  box-shadow: 0 2px 4px rgba(0, 0, 0, 0.1);
  font-size: 14px;
  color: #606266;
  cursor: default;
}

.stat-item i {
  font-size: 16px;
}

.stat-recommended i {
  color: #67c23a;
}

.stat-hot i {
  color: #e6a23c;
}

.stat-avg i {
  color: #409eff;
}

.filter-section {
  background: #ffffff;
  padding: 24px;
  border-radius: 8px;
  box-shadow: 0 2px 8px rgba(0, 0, 0, 0.1);
  margin-bottom: 20px;
  transition: box-shadow 0.3s ease;
}

.filter-section:hover {
  box-shadow: 0 4px 12px rgba(0, 0, 0, 0.15);
}

.filter-row {
  display: flex;
  align-items: center;
  flex-wrap: wrap;
  gap: 15px;
}

.filter-actions {
  display: flex;
  gap: 10px;
  margin-left: auto;
}

.batch-selection {
  background: #ecf5ff;
  border: 1px solid #b3d8ff;
  border-radius: 6px;
  padding: 12px 16px;
  margin-bottom: 16px;
  display: flex;
  align-items: center;
  justify-content: space-between;
  flex-wrap: wrap;
  gap: 12px;
}

.batch-actions {
  display: flex;
  gap: 8px;
  flex-wrap: wrap;
}

.selected-count {
  font-weight: 600;
  color: #409eff;
  margin: 0 4px;
}

.pagination-container {
  margin-top: 24px;
  text-align: center;
  padding: 20px;
  background: #ffffff;
  border-radius: 8px;
  box-shadow: 0 2px 8px rgba(0, 0, 0, 0.1);
  transition: box-shadow 0.3s ease;
}

.pagination-container:hover {
  box-shadow: 0 4px 12px rgba(0, 0, 0, 0.15);
}

/* 内容预览样式 */
.content-preview {
  padding: 8px 0;
}

.content-text {
  margin-bottom: 8px;
  line-height: 1.5;
  color: #303133;
  overflow: hidden;
  text-overflow: ellipsis;
  display: -webkit-box;
  -webkit-line-clamp: 2;
  line-clamp: 2;
  -webkit-box-orient: vertical;
}

.content-text:hover {
  color: #409eff;
}

.content-topics {
  margin-bottom: 8px;
}

.more-topics {
  font-size: 12px;
  color: #909399;
  margin-left: 5px;
}

.content-images {
  display: flex;
  gap: 8px;
}

.content-image {
  width: 60px;
  height: 60px;
  object-fit: cover;
  border-radius: 4px;
  cursor: pointer;
  transition: transform 0.2s ease;
}

.content-image:hover {
  transform: scale(1.05);
}

.image-count {
  display: flex;
  align-items: center;
  justify-content: center;
  width: 60px;
  height: 60px;
  background: #f5f7fa;
  border-radius: 4px;
  color: #909399;
  font-size: 14px;
}

/* 歌曲内容样式 */
.content-song {
  margin-top: 10px;
}

.song-preview {
  display: flex;
  align-items: center;
  gap: 10px;
  padding: 10px;
  background: #f5f7fa;
  border-radius: 6px;
}

.song-cover {
  width: 40px;
  height: 40px;
  border-radius: 4px;
  object-fit: cover;
}

.song-info {
  flex: 1;
}

.song-name {
  font-size: 14px;
  font-weight: 500;
  color: #303133;
  margin-bottom: 2px;
}

.song-artist {
  font-size: 12px;
  color: #909399;
}

/* 商品内容样式 */
.content-product {
  margin-top: 10px;
}
.product-preview {
  display: flex;
  align-items: center;
  gap: 10px;
  padding: 10px;
  background: #f5f7fa;
  border-radius: 6px;
}
.product-cover {
  width: 40px;
  height: 40px;
  border-radius: 4px;
  object-fit: cover;
}
.product-info {
  flex: 1;
}
.product-name {
  font-size: 14px;
  font-weight: 500;
  color: #303133;
  margin-bottom: 2px;
}
.product-price {
  font-size: 12px;
  color: #f56c6c;
}

/* 详情页歌曲样式 */
.detail-song {
  margin-top: 20px;
}

.song-preview-card {
  display: flex;
  align-items: center;
  gap: 15px;
  padding: 15px;
  background: #f5f7fa;
  border-radius: 8px;
}

.song-cover-large {
  width: 80px;
  height: 80px;
  border-radius: 6px;
  object-fit: cover;
}

.song-info-detail {
  flex: 1;
}

.song-name-large {
  font-size: 18px;
  font-weight: 600;
  color: #303133;
  margin-bottom: 5px;
}

.song-artist-large {
  font-size: 14px;
  color: #606266;
}

/* 用户头像单元格 */
.user-cell {
  display: flex;
  align-items: center;
  gap: 8px;
}

.user-avatar-small {
  width: 30px;
  height: 30px;
  border-radius: 50%;
  object-fit: cover;
}

/* 互动数据样式 */
.interaction-stats {
  display: flex;
  justify-content: center;
  gap: 20px;
}

.stat-item {
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 4px;
}

.stat-item i {
  font-size: 16px;
  color: #909399;
}

.stat-item span {
  font-size: 14px;
  color: #606266;
}

/* 详情对话框样式 */
.content-detail {
  padding: 10px 0;
}

.user-info {
  display: flex;
  align-items: center;
  margin-bottom: 20px;
  padding-bottom: 16px;
  border-bottom: 1px solid #ebeef5;
}

.user-avatar {
  width: 50px;
  height: 50px;
  border-radius: 50%;
  object-fit: cover;
  margin-right: 12px;
}

.user-detail {
  flex: 1;
}

.user-name {
  font-weight: 600;
  color: #303133;
  margin-bottom: 4px;
  display: flex;
  align-items: center;
  gap: 8px;
}

.post-info {
  display: flex;
  gap: 16px;
  font-size: 12px;
  color: #909399;
}

.post-location i {
  margin-right: 4px;
}

.user-actions {
  display: flex;
  gap: 8px;
}

.content-body {
  margin-bottom: 20px;
  padding-bottom: 20px;
  border-bottom: 1px solid #ebeef5;
}

.content-text {
  margin: 0 0 16px 0;
  line-height: 1.6;
  color: #303133;
  white-space: pre-wrap;
}

.content-topics-detail {
  margin-bottom: 16px;
}

.topic-label {
  font-size: 14px;
  color: #909399;
  margin-right: 8px;
}

.detail-images {
  margin-top: 12px;
}

.detail-image {
  width: 100%;
  height: 120px;
  object-fit: cover;
  border-radius: 4px;
  cursor: pointer;
  transition: transform 0.2s ease;
}

.detail-image:hover {
  transform: scale(1.02);
}

.content-stats {
  margin-bottom: 20px;
  padding-bottom: 20px;
  border-bottom: 1px solid #ebeef5;
}

.stats-grid {
  display: grid;
  grid-template-columns: repeat(4, 1fr);
  gap: 16px;
}

.stat-card {
  background: #f5f7fa;
  border-radius: 6px;
  padding: 16px;
  text-align: center;
}

.stat-value {
  font-size: 24px;
  font-weight: 600;
  color: #303133;
  margin-bottom: 4px;
}

.stat-label {
  font-size: 12px;
  color: #909399;
}

.recommend-section {
  margin-top: 20px;
}

.recommend-section h4 {
  margin: 0 0 12px 0;
  color: #303133;
  font-size: 16px;
  font-weight: 600;
  display: flex;
  align-items: center;
  gap: 6px;
}

.recommend-section h4 i {
  color: #e6a23c;
}

.recommend-reason {
  padding: 12px;
  background: #fdf6ec;
  border-radius: 4px;
  border-left: 4px solid #e6a23c;
  color: #606266;
  line-height: 1.5;
}

/* 热度设置对话框样式 */
.hot-score-dialog-content {
  padding: 10px 0;
}

.hot-score-tips {
  margin-top: 8px;
}

.tip-high {
  color: #f56c6c;
  font-size: 12px;
  margin-bottom: 8px;
  display: flex;
  align-items: center;
  gap: 4px;
}

.tip-levels {
  display: flex;
  justify-content: space-between;
  font-size: 12px;
  color: #909399;
}

.tip-levels span {
  padding: 2px 6px;
  border-radius: 3px;
  transition: all 0.3s;
}

.tip-levels span.active {
  background: #ecf5ff;
  color: #409eff;
  font-weight: 500;
}

/* 批量操作对话框样式 */
.batch-dialog-content {
  padding: 10px 0;
}

.selected-count-info {
  margin-top: 16px;
  padding: 12px;
  background: #f5f7fa;
  border-radius: 4px;
  text-align: center;
  color: #606266;
  font-weight: 500;
}

/* 表格样式优化 */
::v-deep .el-table {
  border-radius: 8px;
  overflow: hidden;
  box-shadow: 0 2px 8px rgba(0, 0, 0, 0.1);
  background: #ffffff;
}

::v-deep .el-table th {
  background-color: #f5f7fa;
  color: #303133;
  font-weight: 600;
  text-align: center;
  height: 50px;
  line-height: 50px;
}

::v-deep .el-table td {
  text-align: center;
  height: 70px;
  line-height: 70px;
  border-bottom: 1px solid #f0f2f5;
}

::v-deep .el-table__header-wrapper {
  border-radius: 8px 8px 0 0;
}

::v-deep .el-table__body-wrapper {
  border-radius: 0 0 8px 8px;
}

::v-deep .el-table--border {
  border: none;
}

::v-deep .el-table .cell {
  display: flex;
  align-items: center;
  justify-content: center;
}

::v-deep .el-table .cell:not(.el-table__selection) {
  flex-direction: column;
}

/* 表格行悬停效果 */
::v-deep .el-table__body tr:hover > td {
  background-color: #f8f9fa !important;
  transition: background-color 0.2s ease;
}

/* 按钮样式优化 */
::v-deep .el-button {
  margin: 0 2px;
  border-radius: 4px;
  transition: all 0.3s ease;
  min-width: 60px;
}

::v-deep .el-button--mini {
  padding: 4px 8px;
  font-size: 12px;
}

::v-deep .el-button:hover {
  transform: translateY(-1px);
  box-shadow: 0 2px 8px rgba(0, 0, 0, 0.15);
}

::v-deep .el-button:active {
  transform: translateY(0);
}

/* 弹窗样式优化 */
::v-deep .el-dialog__body {
  padding: 20px 24px;
}

::v-deep .el-dialog__footer {
  padding: 16px 24px;
  border-top: 1px solid #ebeef5;
}

/* ================ 举报管理样式 ================ */
.report-management {
  background: #ffffff;
  border-radius: 8px;
  padding: 20px;
  box-shadow: 0 2px 8px rgba(0, 0, 0, 0.1);
}

.report-stats {
  margin-bottom: 20px;
}

.report-stats .stat-card {
  text-align: center;
  border: none;
  box-shadow: 0 2px 8px rgba(0, 0, 0, 0.1);
  transition: transform 0.3s ease;
}

.report-stats .stat-card:hover {
  transform: translateY(-5px);
}

.report-stats .stat-title {
  color: #909399;
  font-size: 14px;
  margin-bottom: 8px;
}

.report-stats .stat-value {
  font-size: 24px;
  font-weight: 600;
  color: #303133;
}

.report-filter {
  margin-bottom: 20px;
  padding: 16px;
  background: #f5f7fa;
  border-radius: 6px;
}

.filter-form {
  margin-bottom: 0;
}

/* 举报人信息 */
.reporter-info {
  display: flex;
  align-items: center;
  gap: 8px;
  justify-content: center;
}

.reporter-avatar {
  width: 30px;
  height: 30px;
  border-radius: 50%;
  object-fit: cover;
}

/* 目标信息 */
.target-info {
  max-height: 80px;
  overflow: hidden;
  padding: 5px 0;
}

.target-content {
  font-size: 13px;
  text-align: left;
}

.target-content .content-preview {
  margin-bottom: 4px;
  line-height: 1.4;
  color: #606266;
  display: -webkit-box;
  -webkit-line-clamp: 2;
  line-clamp: 2;
  -webkit-box-orient: vertical;
  overflow: hidden;
}

.target-meta {
  font-size: 12px;
  color: #909399;
}

/* 举报理由 */
.report-reason {
  max-height: 100px;
  overflow: hidden;
  padding: 5px 0;
}

.reason-text {
  margin-bottom: 6px;
  line-height: 1.4;
  color: #606266;
  font-size: 13px;
  text-align: left;
}

.reason-meta {
  display: flex;
  align-items: center;
  gap: 8px;
  justify-content: flex-start;
}

/* 举报详情对话框 */
.report-detail {
  padding: 10px 0;
}

.report-detail .section {
  margin-bottom: 24px;
}

.report-detail .section-title {
  margin: 0 0 12px 0;
  font-size: 16px;
  font-weight: 600;
  color: #303133;
  padding-bottom: 8px;
  border-bottom: 1px solid #ebeef5;
}

.report-detail .reason-content {
  padding: 12px;
  background: #f5f7fa;
  border-radius: 4px;
  line-height: 1.5;
  color: #606266;
  border-left: 4px solid #409eff;
}

.report-detail .reported-content {
  padding: 12px;
  background: #fafafa;
  border-radius: 4px;
  border: 1px solid #ebeef5;
}

.report-detail .post-preview,
.report-detail .comment-preview,
.report-detail .user-preview {
  font-size: 14px;
  color: #606266;
}

/* 处理举报对话框新增样式 */
.resolve-dialog-content {
  padding: 10px 0;
}

.action-tips {
  margin-top: 8px;
  padding: 8px 12px;
  background: #f5f7fa;
  border-radius: 4px;
}

.action-tips p {
  margin: 4px 0;
  font-size: 12px;
  line-height: 1.4;
  color: #606266;
}

.action-tips i {
  margin-right: 4px;
  color: #e6a23c;
}

/* 响应式调整 */
@media (max-width: 1200px) {
  .filter-row {
    gap: 10px;
  }
  
  .filter-row > * {
    flex: 1;
    min-width: 150px;
  }
  
  .filter-actions {
    margin-left: 0;
    width: 100%;
    justify-content: center;
  }
  
  .stats-summary {
    gap: 12px;
  }
  
  .stat-item {
    padding: 6px 12px;
  }
  
  .report-stats .el-col {
    margin-bottom: 15px;
  }
}

@media (max-width: 768px) {
  .social-content-management {
    padding: 16px;
  }
  
  .page-header {
    flex-direction: column;
    align-items: flex-start;
  }
  
  .stats-summary {
    width: 100%;
    justify-content: space-between;
  }
  
  .filter-row {
    flex-direction: column;
    align-items: stretch;
  }
  
  .filter-row > * {
    width: 100% !important;
    margin-left: 0 !important;
  }
  
  .user-info {
    flex-direction: column;
    align-items: flex-start;
  }
  
  .user-actions {
    margin-top: 12px;
  }
  
  .stats-grid {
    grid-template-columns: repeat(2, 1fr);
  }
  
  .management-tabs {
    padding: 0 10px;
  }
  
  .report-filter .el-form-item {
    margin-bottom: 10px;
    width: 100%;
  }
  
  .report-filter .el-form-item__content {
    width: 100%;
  }
  
  .report-filter .el-select,
  .report-filter .el-date-picker {
    width: 100%;
  }
}

@media (max-width: 480px) {
  .management-tabs {
    padding: 0 5px;
  }
  
  ::v-deep .el-tabs__item {
    padding: 0 10px;
    font-size: 14px;
  }
  
  .content-management,
  .report-management {
    padding: 15px;
  }
  
  .report-stats .el-col {
    width: 100%;
  }
  
  .report-stats .stat-card {
    margin-bottom: 10px;
  }
}
</style>