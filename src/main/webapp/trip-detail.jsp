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
  <title>行程详情 - AI旅行规划</title>
  <link rel="stylesheet" href="<%= basePath %>/css/style.css">
</head>
<body>
  <!-- Navigation Placeholder -->
  <div id="nav-placeholder" data-page="trips"></div>

  <main class="page-content">
    <div class="container">
      <!-- Back link -->
      <a href="<%= basePath %>/trips.jsp" class="btn btn-ghost mb-16">&larr; 返回行程列表</a>

      <!-- Loading state -->
      <div id="loading-state" class="text-center" style="padding:60px;">
        <div class="spinner" style="margin:0 auto;"></div>
        <p class="text-muted mt-12">加载行程详情...</p>
      </div>

      <!-- Error state -->
      <div id="error-state" class="empty-state hidden">
        <div class="empty-state-icon">&#9888;</div>
        <h3 class="empty-state-title" id="error-message">行程加载失败</h3>
        <a href="<%= basePath %>/trips.jsp" class="btn btn-primary mt-16">返回行程列表</a>
      </div>

      <!-- Content Section (hidden initially) -->
      <section id="content-section" class="hidden">
        <!-- Trip Info Header -->
        <div class="card mb-24">
          <div class="result-header" style="margin-bottom:0;">
            <div class="result-meta" id="detail-meta"></div>
            <div class="result-actions">
              <button class="btn btn-secondary" id="toggle-edit-btn">
                &#9998; 编辑行程
              </button>
              <button class="btn btn-secondary" id="export-btn">
                &#128196; 导出TXT
              </button>
              <button class="btn btn-danger" id="delete-btn">
                &#128465; 删除
              </button>
            </div>
          </div>
        </div>

        <!-- Edit Mode Notice (hidden) -->
        <div id="edit-notice" class="hidden mb-16">
          <div class="card" style="border-color:var(--color-warning);background:#fffbeb;">
            <p style="font-size:0.9rem;color:#92400e;">
              &#9888; 编辑模式已开启：您可以修改行程概览、每天的主题和内容。修改完成后请点击"保存修改"。
            </p>
          </div>
        </div>

        <!-- Itinerary View (read-only) -->
        <div id="itinerary-view"></div>

        <!-- Itinerary Edit Form (hidden) -->
        <div id="itinerary-edit" class="hidden"></div>

        <!-- Edit Actions -->
        <div id="edit-actions" class="hidden edit-actions">
          <button class="btn btn-secondary" id="cancel-edit-btn">取消编辑</button>
          <button class="btn btn-primary btn-lg" id="save-edit-btn">保存修改</button>
        </div>
      </section>
    </div>
  </main>

  <script src="<%= basePath %>/js/app.js"></script>
  <script>
    /* ==================== Trip Detail Page Logic ==================== */
    (function() {
      'use strict';

      window.__BASE_PATH = '<%= basePath %>';

      var tripId = null;
      var tripData = null;    // The trip object from API
      var tripDays = null;    // Array of trip day objects
      var isEditMode = false;

      // -------------------- Init --------------------
      onReady(function() {
        initNavigation();

        tripId = getUrlParam('id');
        if (!tripId) {
          showError('缺少行程ID参数。请从行程列表中选择一个行程。');
          return;
        }

        loadTripDetail();
      });

      // -------------------- Load Trip Detail --------------------
      function loadTripDetail() {
        showLoading(true);

        API.get('/api/trips/detail?id=' + tripId)
          .then(function(res) {
            showLoading(false);

            if (res.code === 200) {
              tripData = res.data.trip;
              tripDays = res.data.tripDays || [];
              renderContent();
            } else if (res.code === 404) {
              showError('该行程不存在或已被删除');
            } else {
              showError(res.msg || '加载行程详情失败');
            }
          })
          .catch(function(err) {
            showLoading(false);
            showError(err.message || '网络错误，请稍后重试');
          });
      }

      // -------------------- Show/Hide States --------------------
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

      // -------------------- Render Content --------------------
      function renderContent() {
        var section = document.getElementById('content-section');
        section.classList.remove('hidden');

        // Build meta
        var totalCost = '';
        if (tripData && tripData.itineraryJson) {
          try {
            var itin = typeof tripData.itineraryJson === 'string'
              ? JSON.parse(tripData.itineraryJson)
              : tripData.itineraryJson;
            if (itin.totalEstimatedCost) {
              totalCost = itin.totalEstimatedCost;
            }
          } catch (e) {}
        }

        var metaContainer = document.getElementById('detail-meta');
        metaContainer.innerHTML =
          '<div class="result-meta-item">' +
            '<span class="result-meta-label">目的地</span>' +
            '<span class="result-meta-value">' + escapeHtml(tripData.destinationName) + '</span>' +
          '</div>' +
          '<div class="result-meta-item">' +
            '<span class="result-meta-label">天数</span>' +
            '<span class="result-meta-value">' + tripData.durationDays + '天</span>' +
          '</div>' +
          '<div class="result-meta-item">' +
            '<span class="result-meta-label">预算</span>' +
            '<span class="result-meta-value">' + getBudgetLabel(tripData.budgetLevel) + '</span>' +
          '</div>' +
          '<div class="result-meta-item">' +
            '<span class="result-meta-label">出行人群</span>' +
            '<span class="result-meta-value">' + escapeHtml(tripData.peopleInfo || '单人') + '</span>' +
          '</div>' +
          (totalCost ? '<div class="result-meta-item">' +
            '<span class="result-meta-label">预估总费用</span>' +
            '<span class="result-meta-value text-primary">¥' + escapeHtml(String(totalCost)) + '</span>' +
          '</div>' : '');

        // Render view
        renderView();

        // Bind buttons
        bindButtons();
      }

      function renderView() {
        var viewContainer = document.getElementById('itinerary-view');
        viewContainer.innerHTML = renderItinerary(tripData, tripDays);
        viewContainer.classList.remove('hidden');
        document.getElementById('itinerary-edit').classList.add('hidden');
        document.getElementById('edit-actions').classList.add('hidden');
        document.getElementById('edit-notice').classList.add('hidden');
        document.getElementById('toggle-edit-btn').innerHTML = '&#9998; 编辑行程';
        isEditMode = false;
      }

      // -------------------- Edit Mode --------------------
      function enterEditMode() {
        isEditMode = true;
        document.getElementById('itinerary-view').classList.add('hidden');
        document.getElementById('edit-actions').classList.remove('hidden');
        document.getElementById('edit-notice').classList.remove('hidden');
        document.getElementById('toggle-edit-btn').innerHTML = '&#128065; 预览';

        renderEditForm();
        window.scrollTo({ top: 0, behavior: 'smooth' });
      }

      function renderEditForm() {
        var container = document.getElementById('itinerary-edit');
        container.classList.remove('hidden');
        var html = '';

        // Parse itineraryJson for overview editing
        var itineraryJson = null;
        if (tripData && tripData.itineraryJson) {
          try {
            itineraryJson = typeof tripData.itineraryJson === 'string'
              ? JSON.parse(tripData.itineraryJson)
              : tripData.itineraryJson;
          } catch (e) {}
        }

        // Editable overview
        html += '<div class="card mb-20">';
        html += '<div class="card-body">';
        html += '<label class="form-label">行程概览</label>';
        html += '<textarea class="form-textarea" id="edit-overview" rows="3">' +
          escapeHtml(itineraryJson ? itineraryJson.overview || '' : '') +
          '</textarea>';
        html += '</div></div>';

        // Editable days
        if (tripDays && tripDays.length > 0) {
          tripDays.forEach(function(day, idx) {
            html += '<div class="card day-card edit-day-card" data-day-index="' + idx + '">';
            html += '<div class="day-card-header">';
            html += '<span class="day-number">' + day.dayNumber + '</span>';
            html += '<input type="text" class="form-input flex-1 ml-8" value="' +
              escapeHtml(day.theme || '') + '" data-field="theme" data-day="' + idx + '" placeholder="当日主题">';
            html += '<input type="text" class="form-input" style="width:120px;" value="' +
              escapeHtml(String(day.estimatedCost || '')) + '" data-field="estimatedCost" data-day="' + idx + '" placeholder="费用">';
            html += '</div>';

            // Time slots
            ['morning', 'afternoon', 'evening'].forEach(function(slotName) {
              var slotJson = slotName === 'morning' ? day.morningJson :
                             slotName === 'afternoon' ? day.afternoonJson : day.eveningJson;
              var slot = parseTimeSlotJson(slotJson);
              var labels = { morning: '上午', afternoon: '下午', evening: '晚上' };

              html += '<div class="form-group" style="margin-top:14px;">';
              html += '<label class="form-label">' + labels[slotName] + '</label>';

              // Attractions
              html += '<div style="margin-bottom:8px;">';
              html += '<span class="text-muted" style="font-size:0.8rem;">景点</span>';
              html += '<div class="edit-entries" data-day="' + idx + '" data-slot="' + slotName + '" data-type="attractions">';
              if (slot.attractions && slot.attractions.length > 0) {
                slot.attractions.forEach(function(item) {
                  html += '<div class="edit-entry-item mt-8">' +
                    '<input type="text" class="form-input" value="' + escapeHtml(item) + '">' +
                    '<button type="button" class="btn btn-danger btn-sm btn-icon edit-remove-entry">X</button>' +
                    '</div>';
                });
              }
              html += '</div>';
              html += '<button type="button" class="btn btn-ghost btn-sm edit-add-entry mt-8" ' +
                'data-day="' + idx + '" data-slot="' + slotName + '" data-type="attractions">+ 添加景点</button>';
              html += '</div>';

              // Activities
              html += '<div style="margin-bottom:8px;">';
              html += '<span class="text-muted" style="font-size:0.8rem;">活动</span>';
              html += '<div class="edit-entries" data-day="' + idx + '" data-slot="' + slotName + '" data-type="activities">';
              if (slot.activities && slot.activities.length > 0) {
                slot.activities.forEach(function(item) {
                  html += '<div class="edit-entry-item mt-8">' +
                    '<input type="text" class="form-input" value="' + escapeHtml(item) + '">' +
                    '<button type="button" class="btn btn-danger btn-sm btn-icon edit-remove-entry">X</button>' +
                    '</div>';
                });
              }
              html += '</div>';
              html += '<button type="button" class="btn btn-ghost btn-sm edit-add-entry mt-8" ' +
                'data-day="' + idx + '" data-slot="' + slotName + '" data-type="activities">+ 添加活动</button>';
              html += '</div>';

              // Tips
              html += '<div style="margin-bottom:8px;">';
              html += '<span class="text-muted" style="font-size:0.8rem;">贴士</span>';
              html += '<input type="text" class="form-input mt-8" value="' + escapeHtml(slot.tips || '') + '" ' +
                'data-day="' + idx + '" data-slot="' + slotName + '" data-field="tips">';
              html += '</div>';

              html += '</div>'; // form-group
            });

            html += '</div>'; // day-card
          });

          // General tips
          html += '<div class="card mb-20"><div class="card-body">';
          html += '<label class="form-label">通用贴士（一行一条）</label>';
          var generalTips = itineraryJson && itineraryJson.generalTips ? itineraryJson.generalTips : [];
          html += '<textarea class="form-textarea" id="edit-general-tips" rows="4">' +
            escapeHtml(generalTips.join('\n')) +
            '</textarea>';
          html += '</div></div>';
        }

        container.innerHTML = html;

        // Bind edit entry buttons
        bindEditEntryEvents();
      }

      function bindEditEntryEvents() {
        // Remove entry
        document.querySelectorAll('.edit-remove-entry').forEach(function(btn) {
          btn.addEventListener('click', function() {
            var entry = btn.closest('.edit-entry-item');
            if (entry) entry.parentNode.removeChild(entry);
          });
        });

        // Add entry
        document.querySelectorAll('.edit-add-entry').forEach(function(btn) {
          btn.addEventListener('click', function() {
            var dayIdx = btn.getAttribute('data-day');
            var slotName = btn.getAttribute('data-slot');
            var type = btn.getAttribute('data-type');
            var targetSelector = '.edit-entries[data-day="' + dayIdx + '"][data-slot="' + slotName + '"][data-type="' + type + '"]';
            var target = document.querySelector(targetSelector);
            if (target) {
              var entry = document.createElement('div');
              entry.className = 'edit-entry-item mt-8';
              entry.innerHTML =
                '<input type="text" class="form-input" placeholder="输入内容">' +
                '<button type="button" class="btn btn-danger btn-sm btn-icon edit-remove-entry">X</button>';
              target.appendChild(entry);

              // Bind remove on new entry
              entry.querySelector('.edit-remove-entry').addEventListener('click', function() {
                entry.parentNode.removeChild(entry);
              });
            }
          });
        });
      }

      // -------------------- Save Edit --------------------
      function saveEdit() {
        // Collect overview and general tips
        var overviewEl = document.getElementById('edit-overview');
        var overviewText = overviewEl ? overviewEl.value.trim() : '';

        var generalTipsEl = document.getElementById('edit-general-tips');
        var tipsText = generalTipsEl ? generalTipsEl.value.trim() : '';

        // Build new itineraryJson
        var itineraryJson = {};
        if (tripData && tripData.itineraryJson) {
          try {
            itineraryJson = typeof tripData.itineraryJson === 'string'
              ? JSON.parse(tripData.itineraryJson)
              : tripData.itineraryJson;
          } catch (e) {
            itineraryJson = {};
          }
        }
        itineraryJson.overview = overviewText;
        itineraryJson.generalTips = tipsText ? tipsText.split('\n').filter(function(l) { return l.trim(); }) : [];

        // Build updated tripDays
        var updatedDays = [];

        document.querySelectorAll('.edit-day-card').forEach(function(dayCard) {
          var idx = parseInt(dayCard.getAttribute('data-day-index'), 10);
          var originalDay = tripDays[idx];
          if (!originalDay) return;

          var themeInput = dayCard.querySelector('[data-field="theme"]');
          var costInput = dayCard.querySelector('[data-field="estimatedCost"]');
          var theme = themeInput ? themeInput.value.trim() : (originalDay.theme || '');
          var cost = costInput ? costInput.value.trim() : (originalDay.estimatedCost || '');

          var dayObj = {
            dayNumber: originalDay.dayNumber,
            theme: theme,
            estimatedCost: cost,
            morningJson: collectSlotData(dayCard, idx, 'morning'),
            afternoonJson: collectSlotData(dayCard, idx, 'afternoon'),
            eveningJson: collectSlotData(dayCard, idx, 'evening')
          };

          updatedDays.push(dayObj);
        });

        // Update totalEstimatedCost
        var totalCost = 0;
        updatedDays.forEach(function(d) {
          var c = parseFloat(d.estimatedCost);
          if (!isNaN(c)) totalCost += c;
        });
        itineraryJson.totalEstimatedCost = totalCost;

        // Build request
        var payload = {
          destinationName: tripData.destinationName,
          durationDays: tripData.durationDays,
          budgetLevel: tripData.budgetLevel,
          peopleInfo: tripData.peopleInfo || '单人',
          itineraryJson: JSON.stringify(itineraryJson),
          tripDays: updatedDays
        };

        var saveBtn = document.getElementById('save-edit-btn');
        saveBtn.disabled = true;
        saveBtn.textContent = '保存中...';

        API.put('/api/trips/detail?id=' + tripId, payload)
          .then(function(res) {
            saveBtn.disabled = false;
            saveBtn.textContent = '保存修改';

            if (res.code === 200) {
              Toast.success('行程更新成功');
              // Reload to get fresh data
              loadTripDetail();
            } else {
              Toast.error(res.msg || '更新失败');
            }
          })
          .catch(function(err) {
            saveBtn.disabled = false;
            saveBtn.textContent = '保存修改';
            Toast.error(err.message || '更新失败');
          });
      }

      function collectSlotData(dayCard, idx, slotName) {
        var entries = dayCard.querySelectorAll('.edit-entries[data-day="' + idx + '"][data-slot="' + slotName + '"]');
        var attractions = [];
        var activities = [];
        var tips = '';

        entries.forEach(function(entryDiv) {
          var type = entryDiv.getAttribute('data-type');
          var inputs = entryDiv.querySelectorAll('input');
          var values = [];
          inputs.forEach(function(inp) {
            var v = inp.value.trim();
            if (v) values.push(v);
          });
          if (type === 'attractions') attractions = values;
          if (type === 'activities') activities = values;
        });

        var tipsEl = dayCard.querySelector('input[data-day="' + idx + '"][data-slot="' + slotName + '"][data-field="tips"]');
        if (tipsEl) tips = tipsEl.value.trim();

        return JSON.stringify({
          attractions: attractions,
          activities: activities,
          tips: tips
        });
      }

      // -------------------- Action Buttons --------------------
      function bindButtons() {
        var toggleBtn = document.getElementById('toggle-edit-btn');
        toggleBtn.onclick = function() {
          if (isEditMode) {
            renderView();
          } else {
            enterEditMode();
          }
        };

        var cancelBtn = document.getElementById('cancel-edit-btn');
        cancelBtn.onclick = function() {
          renderView();
        };

        var saveBtn = document.getElementById('save-edit-btn');
        saveBtn.onclick = function() {
          Confirm.show('确认保存', '确定要保存当前修改吗？这将会覆盖原有行程数据。', '保存', '取消')
            .then(function(confirmed) {
              if (confirmed) saveEdit();
            });
        };

        var exportBtn = document.getElementById('export-btn');
        exportBtn.onclick = function() {
          var filename = 'travel_' + tripId + '.txt';
          Toast.info('正在导出行程...');
          API.downloadBlob('/api/trips/export?id=' + tripId, filename)
            .then(function() {
              Toast.success('行程导出成功');
            })
            .catch(function(err) {
              Toast.error(err.message || '导出失败');
            });
        };

        var deleteBtn = document.getElementById('delete-btn');
        deleteBtn.onclick = function() {
          Confirm.show('确认删除', '确定要删除这个行程吗？删除后无法恢复。', '删除', '取消')
            .then(function(confirmed) {
              if (!confirmed) return;

              API.del('/api/trips/detail?id=' + tripId)
                .then(function(res) {
                  if (res.code === 200) {
                    Toast.success('行程已删除');
                    setTimeout(function() {
                      window.location.href = '<%= basePath %>/trips.jsp';
                    }, 800);
                  } else {
                    Toast.error(res.msg || '删除失败');
                  }
                })
                .catch(function(err) {
                  Toast.error(err.message || '删除失败');
                });
            });
        };
      }

    })();
  </script>
</body>
</html>
