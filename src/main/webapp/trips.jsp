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
  <title>我的行程 - AI旅行规划</title>
  <link rel="stylesheet" href="<%= basePath %>/css/style.css">
</head>
<body>
  <!-- Navigation Placeholder -->
  <div id="nav-placeholder" data-page="trips"></div>

  <main class="page-content">
    <div class="container">
      <!-- Page Header -->
      <section class="hero">
        <h1 class="hero-title">我的行程</h1>
        <p class="hero-subtitle">管理您保存的所有旅行行程</p>
      </section>

      <!-- Trip List Container -->
      <section id="trip-list-container">
        <!-- Cards will be rendered here dynamically -->
      </section>

      <!-- Pagination -->
      <div id="pagination-container"></div>

      <!-- Empty State (hidden by default) -->
      <div class="empty-state hidden" id="empty-state">
        <div class="empty-state-icon">&#128747;</div>
        <h3 class="empty-state-title">还没有保存的行程</h3>
        <p class="empty-state-desc">去生成一个专属于您的旅行计划吧~</p>
        <a href="<%= basePath %>/index.jsp" class="btn btn-primary btn-lg">生成行程</a>
      </div>
    </div>
  </main>

  <script src="<%= basePath %>/js/app.js"></script>
  <script>
    /* ==================== Trips List Page Logic ==================== */
    (function() {
      'use strict';

      window.__BASE_PATH = '<%= basePath %>';

      var currentPage = 1;
      var pageSize = 10;
      var total = 0;

      // -------------------- Init --------------------
      onReady(function() {
        initNavigation();
        loadTrips(currentPage);
      });

      // -------------------- Load Trips --------------------
      function loadTrips(page) {
        var container = document.getElementById('trip-list-container');
        var pagination = document.getElementById('pagination-container');
        var emptyState = document.getElementById('empty-state');

        // Show loading state
        container.innerHTML =
          '<div class="text-center" style="padding:40px;">' +
            '<div class="spinner" style="margin:0 auto;"></div>' +
            '<p class="text-muted mt-12">加载行程列表...</p>' +
          '</div>';

        var url = buildUrl('/api/trips', { page: page, pageSize: pageSize });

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
                renderTripCards(res.data.list);
                renderPagination(currentPage, total, pageSize, function(newPage) {
                  loadTrips(newPage);
                  window.scrollTo({ top: 0, behavior: 'smooth' });
                }, '#pagination-container');
              }
            } else {
              container.innerHTML = '';
              Toast.error(res.msg || '获取行程列表失败');
            }
          })
          .catch(function(err) {
            container.innerHTML =
              '<div class="text-center" style="padding:40px;">' +
                '<p class="text-danger">加载失败：' + escapeHtml(err.message) + '</p>' +
                '<button class="btn btn-secondary mt-12" onclick="loadTrips(' + page + ')">重试</button>' +
              '</div>';
          });
      }

      // Expose for retry button
      window.loadTrips = loadTrips;

      // -------------------- Render Trip Cards --------------------
      function renderTripCards(list) {
        var container = document.getElementById('trip-list-container');
        var html = '';

        list.forEach(function(trip) {
          html +=
            '<div class="card trip-card" style="margin-bottom:16px;">' +
              '<div class="trip-card-info">' +
                '<h3 class="trip-card-destination">' + escapeHtml(trip.destinationName) + '</h3>' +
                '<div class="trip-card-meta">' +
                  '<span class="trip-card-meta-item">&#128197;</span> ' + escapeHtml(String(trip.durationDays)) + '天</span>' +
                  '<span class="trip-card-meta-item">&#128176;</span> ' + getBudgetLabel(trip.budgetLevel) + '</span>' +
                  '<span class="trip-card-meta-item">&#128101;</span> ' + escapeHtml(trip.peopleInfo || '单人') + '</span>' +
                  '<span class="trip-card-meta-item">&#128197;</span> ' + formatDate(trip.createdAt) + '</span>' +
                '</div>' +
              '</div>' +
              '<div class="trip-card-actions">' +
                '<a class="btn btn-primary btn-sm" href="<%= basePath %>/trip-detail.jsp?id=' + trip.id + '">查看</a>' +
                '<button class="btn btn-secondary btn-sm trip-edit-btn" data-id="' + trip.id + '">编辑</button>' +
                '<button class="btn btn-secondary btn-sm trip-export-btn" data-id="' + trip.id + '">导出</button>' +
                '<button class="btn btn-danger btn-sm trip-delete-btn" data-id="' + trip.id + '">删除</button>' +
              '</div>' +
            '</div>';
        });

        container.innerHTML = html;

        // Bind action buttons
        container.querySelectorAll('.trip-edit-btn').forEach(function(btn) {
          btn.addEventListener('click', function(e) {
            e.stopPropagation();
            var id = btn.getAttribute('data-id');
            window.location.href = '<%= basePath %>/trip-detail.jsp?id=' + id;
          });
        });

        container.querySelectorAll('.trip-export-btn').forEach(function(btn) {
          btn.addEventListener('click', function(e) {
            e.stopPropagation();
            var id = btn.getAttribute('data-id');
            handleExport(id);
          });
        });

        container.querySelectorAll('.trip-delete-btn').forEach(function(btn) {
          btn.addEventListener('click', function(e) {
            e.stopPropagation();
            var id = btn.getAttribute('data-id');
            handleDelete(id);
          });
        });

        // Click card to view detail
        container.querySelectorAll('.trip-card').forEach(function(card) {
          card.addEventListener('click', function() {
            var editBtn = card.querySelector('.trip-edit-btn');
            if (editBtn) {
              var id = editBtn.getAttribute('data-id');
              window.location.href = '<%= basePath %>/trip-detail.jsp?id=' + id;
            }
          });
        });
      }

      // -------------------- Export --------------------
      function handleExport(tripId) {
        var filename = 'travel_' + tripId + '.txt';
        Toast.info('正在导出行程...');
        API.downloadBlob('/api/trips/export?id=' + tripId, filename)
          .then(function() {
            Toast.success('行程导出成功');
          })
          .catch(function(err) {
            Toast.error(err.message || '导出失败');
          });
      }

      // -------------------- Delete --------------------
      function handleDelete(tripId) {
        Confirm.show('确认删除', '确定要删除这个行程吗？删除后无法恢复。', '删除', '取消')
          .then(function(confirmed) {
            if (!confirmed) return;

            API.del('/api/trips/detail?id=' + tripId)
              .then(function(res) {
                if (res.code === 200) {
                  Toast.success('行程已删除');
                  loadTrips(currentPage);
                } else {
                  Toast.error(res.msg || '删除失败');
                }
              })
              .catch(function(err) {
                Toast.error(err.message || '删除失败');
              });
          });
      }

    })();
  </script>
</body>
</html>
