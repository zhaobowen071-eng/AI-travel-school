<%@ page language="java" contentType="text/html; charset=UTF-8" pageEncoding="UTF-8"%>
<%
  // Set base path for JSP context. Used by JS for AJAX calls.
  String basePath = request.getContextPath();
%>
<!DOCTYPE html>
<html lang="zh-CN">
<head>
  <meta charset="UTF-8">
  <meta name="viewport" content="width=device-width, initial-scale=1.0">
  <meta name="base-path" content="<%= basePath %>">
  <title>AI旅行规划 - 生成您的专属行程</title>
  <link rel="stylesheet" href="<%= basePath %>/css/style.css">
</head>
<body>
  <!-- Navigation Placeholder -->
  <div id="nav-placeholder" data-page="generate"></div>

  <!-- Main Content -->
  <main class="page-content">
    <div class="container">
      <!-- Hero Section -->
      <section class="hero">
        <h1 class="hero-title">旅行攻略与 AI 行程规划</h1>
        <p class="hero-subtitle">只需告诉我们目的地和偏好，AI 将为您生成专属旅行行程</p>
      </section>

      <!-- Generate Form Card -->
      <section class="card generate-card">
        <div class="card-body">
          <form id="generate-form" novalidate>
            <!-- Destination -->
            <div class="form-group">
              <label class="form-label" for="destination">
                目的地 <span class="form-required">*</span>
              </label>
              <input
                type="text"
                id="destination"
                class="form-input"
                placeholder="想去哪里？如：东京、巴黎、纽约"
                maxlength="100"
                required
              >
              <span class="form-error-text">请输入目的地名称</span>
            </div>

            <!-- Duration + Budget inline -->
            <div class="form-inline">
              <div class="form-group">
                <label class="form-label" for="days">
                  出行天数 <span class="form-required">*</span>
                </label>
                <input
                  type="number"
                  id="days"
                  class="form-input"
                  value="3"
                  min="1"
                  max="30"
                  required
                >
                <span class="form-error-text">请输入1-30之间的天数</span>
              </div>

              <div class="form-group">
                <label class="form-label" for="budget">
                  预算选择 <span class="form-required">*</span>
                </label>
                <select id="budget" class="form-select" required>
                  <option value="">请选择预算</option>
                  <option value="budget">经济型</option>
                  <option value="standard" selected>标准型</option>
                  <option value="premium">高端型</option>
                </select>
                <span class="form-error-text">请选择预算等级</span>
              </div>
            </div>

            <!-- People -->
            <div class="form-group">
              <label class="form-label" for="people">出行人群（可选）</label>
              <input
                type="text"
                id="people"
                class="form-input"
                placeholder="如：2大1小、情侣、独自旅行"
                maxlength="50"
              >
            </div>

            <!-- Submit -->
            <button type="submit" class="btn btn-primary btn-xl btn-block" id="generate-btn">
              生成行程
            </button>
          </form>
        </div>
      </section>

      <!-- Result Section (initially hidden) -->
      <section class="result-section" id="result-section">
        <!-- Result Header -->
        <div class="result-header" id="result-header">
          <div class="result-meta" id="result-meta"></div>
          <div class="result-actions">
            <button class="btn btn-success" id="save-trip-btn">保存行程</button>
            <button class="btn btn-secondary" id="regenerate-btn">重新生成</button>
          </div>
        </div>

        <!-- Itinerary Content -->
        <div id="itinerary-content"></div>
      </section>
    </div>
  </main>

  <script src="<%= basePath %>/js/app.js"></script>
  <script>
    /* ==================== Index Page Logic ==================== */
    (function() {
      'use strict';

      // Make basePath available to app.js
      window.__BASE_PATH = '<%= basePath %>';

      // Current generated trip data (for save/re-render)
      var currentGenerateResponse = null;

      // -------------------- Init --------------------
      onReady(function() {
        initNavigation();
        bindFormEvents();
      });

      // -------------------- Form Binding --------------------
      function bindFormEvents() {
        var form = document.getElementById('generate-form');
        if (!form) return;

        var destinationInput = document.getElementById('destination');
        var daysInput = document.getElementById('days');
        var budgetSelect = document.getElementById('budget');

        // Real-time validation clear on input
        [destinationInput, daysInput, budgetSelect].forEach(function(el) {
          if (el) {
            el.addEventListener('input', function() {
              validateField(el, getRules(el));
            });
            el.addEventListener('change', function() {
              validateField(el, getRules(el));
            });
          }
        });

        // Form submit
        form.addEventListener('submit', function(e) {
          e.preventDefault();
          handleGenerate();
        });
      }

      function getRules(el) {
        if (el.id === 'destination') return { required: true };
        if (el.id === 'days') return { required: true, min: 1, max: 30 };
        if (el.id === 'budget') return { required: true };
        return {};
      }

      function validateGenerateForm() {
        var form = document.getElementById('generate-form');
        clearFormErrors(form);

        var destinationInput = document.getElementById('destination');
        var daysInput = document.getElementById('days');
        var budgetSelect = document.getElementById('budget');

        var valid = true;
        if (!validateField(destinationInput, getRules(destinationInput))) valid = false;
        if (!validateField(daysInput, getRules(daysInput))) valid = false;
        if (!validateField(budgetSelect, getRules(budgetSelect))) valid = false;

        return valid;
      }

      // -------------------- Handle Generate --------------------
      function handleGenerate() {
        if (!validateGenerateForm()) {
          Toast.warning('请正确填写所有必填项');
          return;
        }

        var destination = document.getElementById('destination').value.trim();
        var days = parseInt(document.getElementById('days').value, 10);
        var budget = document.getElementById('budget').value;
        var people = document.getElementById('people').value.trim() || '单人';

        var btn = document.getElementById('generate-btn');
        btn.disabled = true;
        btn.innerHTML = '<span class="spinner-sm"></span> 生成中...';

        Loading.show('AI正在为您规划' + destination + '的' + days + '天行程');

        API.post('/api/trips/generate', {
          destination: destination,
          days: days,
          budget: budget,
          people: people
        })
        .then(function(res) {
          Loading.hide();
          btn.disabled = false;
          btn.innerHTML = '生成行程';

          if (res.code === 200) {
            currentGenerateResponse = res.data;
            displayResult(res.data);
            Toast.success('行程生成成功！');
          } else {
            Toast.error(res.msg || '生成失败，请稍后重试');
          }
        })
        .catch(function(err) {
          Loading.hide();
          btn.disabled = false;
          btn.innerHTML = '生成行程';
          Toast.error(err.message || '网络错误，请稍后重试');
        });
      }

      // -------------------- Display Result --------------------
      function displayResult(data) {
        var section = document.getElementById('result-section');
        var metaContainer = document.getElementById('result-meta');
        var contentContainer = document.getElementById('itinerary-content');

        // Build header meta
        var totalCost = '';
        if (data.itineraryJson) {
          try {
            var itin = typeof data.itineraryJson === 'string'
              ? JSON.parse(data.itineraryJson)
              : data.itineraryJson;
            if (itin.totalEstimatedCost) {
              totalCost = itin.totalEstimatedCost;
            }
          } catch (e) {}
        }

        metaContainer.innerHTML =
          '<div class="result-meta-item">' +
            '<span class="result-meta-label">目的地</span>' +
            '<span class="result-meta-value">' + escapeHtml(data.destination) + '</span>' +
          '</div>' +
          '<div class="result-meta-item">' +
            '<span class="result-meta-label">天数</span>' +
            '<span class="result-meta-value">' + data.durationDays + '天</span>' +
          '</div>' +
          '<div class="result-meta-item">' +
            '<span class="result-meta-label">预算</span>' +
            '<span class="result-meta-value">' + getBudgetLabel(data.budgetLevel) + '</span>' +
          '</div>' +
          (totalCost ? '<div class="result-meta-item">' +
            '<span class="result-meta-label">预估总费用</span>' +
            '<span class="result-meta-value text-primary">¥' + escapeHtml(String(totalCost)) + '</span>' +
          '</div>' : '');

        // Build itinerary content
        contentContainer.innerHTML = renderItinerary(data, data.tripDays);

        // Show section
        section.classList.add('active');

        // Scroll to result
        section.scrollIntoView({ behavior: 'smooth', block: 'start' });

        // Bind save button
        var saveBtn = document.getElementById('save-trip-btn');
        saveBtn.onclick = function() {
          // Trip is already saved by the generate endpoint (auto-persist).
          // We navigate to the trip detail page.
          if (currentGenerateResponse && currentGenerateResponse.tripId) {
            window.location.href = '<%= basePath %>/trip-detail.jsp?id=' + currentGenerateResponse.tripId;
          } else {
            Toast.info('行程已经自动保存，您可以在"我的行程"中查看');
          }
        };

        // Bind regenerate button
        var regenBtn = document.getElementById('regenerate-btn');
        regenBtn.onclick = function() {
          section.classList.remove('active');
          contentContainer.innerHTML = '';
          metaContainer.innerHTML = '';
          currentGenerateResponse = null;
          document.getElementById('generate-form').scrollIntoView({ behavior: 'smooth' });
        };
      }

    })();
  </script>
</body>
</html>
