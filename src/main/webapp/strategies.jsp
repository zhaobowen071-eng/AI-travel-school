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
  <title>目的地攻略 - AI旅行规划</title>
  <link rel="stylesheet" href="<%= basePath %>/css/style.css">
</head>
<body>
  <!-- Navigation Placeholder -->
  <div id="nav-placeholder" data-page="strategies"></div>

  <main class="page-content">
    <div class="container">
      <!-- Page Header -->
      <section class="hero">
        <h1 class="hero-title">目的地攻略</h1>
        <p class="hero-subtitle">探索热门旅游目的地的实用指南</p>
      </section>

      <!-- Strategy Card Grid -->
      <section id="strategy-grid-container">
        <!-- Cards rendered dynamically -->
      </section>

      <!-- Pagination -->
      <div id="pagination-container"></div>

      <!-- Empty State (hidden by default) -->
      <div class="empty-state hidden" id="empty-state">
        <div class="empty-state-icon">&#127758;</div>
        <h3 class="empty-state-title">暂无攻略数据</h3>
        <p class="empty-state-desc">攻略数据正在准备中，请稍后再来查看</p>
      </div>
    </div>
  </main>

  <script src="<%= basePath %>/js/app.js"></script>
  <script>
    /* ==================== Strategy List Page Logic ==================== */
    (function() {
      'use strict';

      window.__BASE_PATH = '<%= basePath %>';

      var currentPage = 1;
      var pageSize = 10;
      var total = 0;

      // -------------------- Init --------------------
      onReady(function() {
        initNavigation();
        loadStrategies(currentPage);
      });

      // -------------------- Load Strategies --------------------
      function loadStrategies(page) {
        var container = document.getElementById('strategy-grid-container');
        var pagination = document.getElementById('pagination-container');
        var emptyState = document.getElementById('empty-state');

        container.innerHTML =
          '<div class="text-center" style="padding:40px;">' +
            '<div class="spinner" style="margin:0 auto;"></div>' +
            '<p class="text-muted mt-12">加载攻略列表...</p>' +
          '</div>';

        var url = buildUrl('/api/strategies', { page: page, pageSize: pageSize });

        API.get(url)
          .then(function(res) {
            if (res.code === 200) {
              total = res.data.total || 0;
              currentPage = res.data.page || page;

              if (!res.data.list || res.data.list.length === 0) {
                container.innerHTML = '';
                emptyState.classList.remove('hidden');
                pagination.innerHTML = '';
              } else {
                emptyState.classList.add('hidden');
                renderStrategyCards(res.data.list);
                renderPagination(currentPage, total, pageSize, function(newPage) {
                  loadStrategies(newPage);
                  window.scrollTo({ top: 0, behavior: 'smooth' });
                }, '#pagination-container');
              }
            } else {
              container.innerHTML = '';
              Toast.error(res.msg || '获取攻略列表失败');
            }
          })
          .catch(function(err) {
            container.innerHTML =
              '<div class="text-center" style="padding:40px;">' +
                '<p class="text-danger">加载失败：' + escapeHtml(err.message) + '</p>' +
                '<button class="btn btn-secondary mt-12" onclick="window.loadStrategies(' + page + ')">重试</button>' +
              '</div>';
          });
      }

      // Expose for retry
      window.loadStrategies = loadStrategies;

      // -------------------- Destination Icons --------------------
      var DEST_ICONS = {
        // Common destinations get travel icons
        '北京': '&#127753;',
        '上海': '&#127753;',
        '东京': '&#127747;',
        '巴黎': '&#127774;',
        '纽约': '&#127758;',
        '伦敦': '&#127755;',
        '悉尼': '&#127754;',
        '曼谷': '&#127747;',
        '罗马': '&#127747;',
        '巴厘岛': '&#127754;',
        '首尔': '&#127747;',
        '新加坡': '&#127747;',
        '香港': '&#127753;',
        '台北': '&#127753;',
        '京都': '&#127747;',
        '大阪': '&#127747;',
        '清迈': '&#127747;',
        '普吉岛': '&#127754;',
        '马尔代夫': '&#127754;',
        '迪拜': '&#127753;'
      };

      function getDestIcon(name) {
        return DEST_ICONS[name] || '&#127758;';
      }

      // -------------------- Render Cards --------------------
      function renderStrategyCards(list) {
        var container = document.getElementById('strategy-grid-container');
        var html = '<div class="strategy-grid">';

        list.forEach(function(strategy) {
          html +=
            '<a class="card strategy-card" href="<%= basePath %>/strategy-detail.jsp?id=' + strategy.id + '">' +
              '<div class="strategy-card-img">' +
                '<span style="font-size:3rem;">' + getDestIcon(strategy.destinationName) + '</span>' +
              '</div>' +
              '<div class="strategy-card-body">' +
                '<span class="strategy-card-country">' + escapeHtml(strategy.country || '') + '</span>' +
                '<h3 class="strategy-card-name">' + escapeHtml(strategy.destinationName) + '</h3>' +
                '<p class="strategy-card-desc">' + escapeHtml(strategy.description || '') + '</p>' +
              '</div>' +
            '</a>';
        });

        html += '</div>';
        container.innerHTML = html;
      }

    })();
  </script>
</body>
</html>
