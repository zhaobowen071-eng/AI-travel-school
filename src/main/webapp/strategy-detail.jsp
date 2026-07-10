<%@ page language="java" contentType="text/html; charset=UTF-8" pageEncoding="UTF-8"%>
<%
  String basePath = request.getContextPath();
%>
<!DOCTYPE html>
<html lang="zh-CN">
<head>
  <meta charset="UTF-8">
  <meta name="viewport" content="width=device-width, initial-scale=1.0">
  <meta name="base-path" content="<%= basePath %>">
  <title>攻略详情 - AI旅行规划</title>
  <link rel="stylesheet" href="<%= basePath %>/css/style.css">
</head>
<body>
  <!-- Navigation Placeholder -->
  <div id="nav-placeholder" data-page="strategy-detail"></div>

  <main class="page-content">
    <div class="container">
      <!-- Back link -->
      <a href="<%= basePath %>/strategies.jsp" class="btn btn-ghost mb-16">&larr; 返回攻略列表</a>

      <!-- Loading state -->
      <div id="loading-state" class="text-center" style="padding:60px;">
        <div class="spinner" style="margin:0 auto;"></div>
        <p class="text-muted mt-12">加载攻略详情...</p>
      </div>

      <!-- Error state -->
      <div id="error-state" class="empty-state hidden">
        <div class="empty-state-icon">&#9888;</div>
        <h3 class="empty-state-title" id="error-message">攻略加载失败</h3>
        <a href="<%= basePath %>/strategies.jsp" class="btn btn-primary mt-16">返回攻略列表</a>
      </div>

      <!-- Content Section -->
      <section id="content-section" class="hidden">
        <!-- Banner -->
        <div class="detail-banner" id="detail-banner">
          <span class="detail-banner-text" id="banner-text"></span>
        </div>

        <!-- Destination Info -->
        <div class="card mb-24">
          <div class="card-body">
            <h2 class="detail-section-title" style="border-bottom:none;margin-bottom:4px;" id="detail-name"></h2>
            <span class="strategy-card-country" id="detail-country" style="margin-bottom:8px;"></span>
            <p id="detail-description" class="text-muted mt-8" style="font-size:1rem;"></p>
          </div>
        </div>

        <!-- Overview -->
        <div class="detail-section" id="section-overview" style="display:none;">
          <h3 class="detail-section-title">目的地概览</h3>
          <div class="detail-section-body" id="detail-overview"></div>
        </div>

        <!-- Top Attractions -->
        <div class="detail-section" id="section-attractions" style="display:none;">
          <h3 class="detail-section-title">热门景点</h3>
          <div class="attraction-list" id="detail-attractions"></div>
        </div>

        <!-- Cultural Tips -->
        <div class="detail-section" id="section-cultural" style="display:none;">
          <h3 class="detail-section-title">文化贴士</h3>
          <div id="detail-cultural-tips"></div>
        </div>

        <!-- Practical Info -->
        <div class="detail-section" id="section-practical" style="display:none;">
          <h3 class="detail-section-title">实用信息</h3>
          <div id="detail-practical-info"></div>
        </div>
      </section>
    </div>
  </main>

  <script src="<%= basePath %>/js/app.js"></script>
  <script>
    /* ==================== Strategy Detail Page Logic ==================== */
    (function() {
      'use strict';

      window.__BASE_PATH = '<%= basePath %>';

      var strategyId = null;

      // -------------------- Init --------------------
      onReady(function() {
        initNavigation();

        strategyId = getUrlParam('id');
        if (!strategyId) {
          showError('缺少攻略ID参数。请从攻略列表中选择一个攻略。');
          return;
        }

        loadStrategyDetail();
      });

      // -------------------- Load --------------------
      function loadStrategyDetail() {
        showLoading(true);

        API.get('/api/strategies/detail?id=' + strategyId)
          .then(function(res) {
            showLoading(false);

            if (res.code === 200) {
              renderDetail(res.data);
            } else if (res.code === 404) {
              showError('该攻略不存在');
            } else {
              showError(res.msg || '加载攻略详情失败');
            }
          })
          .catch(function(err) {
            showLoading(false);
            showError(err.message || '网络错误，请稍后重试');
          });
      }

      // -------------------- State Helpers --------------------
      function showLoading(show) {
        document.getElementById('loading-state').classList.toggle('hidden', !show);
        document.getElementById('error-state').classList.toggle('hidden', true);
        document.getElementById('content-section').classList.toggle('hidden', show);
      }

      function showError(msg) {
        document.getElementById('loading-state').classList.toggle('hidden', true);
        document.getElementById('error-state').classList.toggle('hidden', false);
        document.getElementById('content-section').classList.toggle('hidden', true);
        document.getElementById('error-message').textContent = msg;
      }

      // -------------------- Render Detail --------------------
      function renderDetail(data) {
        var section = document.getElementById('content-section');
        section.classList.remove('hidden');

        // Banner text
        document.getElementById('banner-text').textContent = data.destinationName || '';
        // Update page title
        document.title = (data.destinationName || '攻略') + ' - AI旅行规划';

        // Name and country
        document.getElementById('detail-name').textContent = data.destinationName || '';
        document.getElementById('detail-country').textContent = data.country || '';
        document.getElementById('detail-description').textContent = data.description || '';

        // Overview
        if (data.overview && data.overview.trim()) {
          document.getElementById('section-overview').style.display = 'block';
          document.getElementById('detail-overview').textContent = data.overview;
        }

        // Top attractions (JSON array string)
        if (data.topAttractions && data.topAttractions.trim()) {
          var attractions = [];
          try {
            attractions = JSON.parse(data.topAttractions);
          } catch (e) {
            // If not valid JSON, try splitting by common delimiters
            attractions = data.topAttractions
              .replace(/[\[\]"']/g, '')
              .split(/[,，;；]/)
              .map(function(s) { return s.trim(); })
              .filter(function(s) { return s.length > 0; });
          }

          if (attractions.length > 0) {
            document.getElementById('section-attractions').style.display = 'block';
            var attHTML = '';
            attractions.forEach(function(att) {
              attHTML += '<div class="attraction-item">' + escapeHtml(att) + '</div>';
            });
            document.getElementById('detail-attractions').innerHTML = attHTML;
          }
        }

        // Cultural tips
        if (data.culturalTips && data.culturalTips.trim()) {
          document.getElementById('section-cultural').style.display = 'block';
          var tipsContainer = document.getElementById('detail-cultural-tips');

          // Try parsing as JSON array first
          var tips = [];
          try {
            tips = JSON.parse(data.culturalTips);
          } catch (e) {
            // Split by newlines or numbered markers
            tips = data.culturalTips
              .split(/[\n\r]+/)
              .map(function(s) { return s.trim(); })
              .filter(function(s) { return s.length > 0; });
          }

          var tipsHTML = '<div class="tips-list">';
          tips.forEach(function(tip) {
            tipsHTML += '<li>' + escapeHtml(tip) + '</li>';
          });
          tipsHTML += '</div>';
          tipsContainer.innerHTML = tipsHTML;
        }

        // Practical info
        if (data.practicalInfo && data.practicalInfo.trim()) {
          document.getElementById('section-practical').style.display = 'block';
          var infoContainer = document.getElementById('detail-practical-info');

          var infos = [];
          try {
            infos = JSON.parse(data.practicalInfo);
          } catch (e) {
            infos = data.practicalInfo
              .split(/[\n\r]+/)
              .map(function(s) { return s.trim(); })
              .filter(function(s) { return s.length > 0; });
          }

          var infoHTML = '<div class="tips-list">';
          infos.forEach(function(info) {
            infoHTML += '<li>' + escapeHtml(info) + '</li>';
          });
          infoHTML += '</div>';
          infoContainer.innerHTML = infoHTML;
        }

        // Scroll to top
        window.scrollTo({ top: 0, behavior: 'smooth' });
      }

    })();
  </script>
</body>
</html>
