/* ============================================================
   旅行攻略与 AI 行程规划平台 - 公共 JavaScript 工具
   ============================================================ */

// -------------------- API Utility --------------------

var API = API || {};

/**
 * Get base path for API calls.
 * Returns the JSP context path (empty string for root context).
 */
API.basePath = (function() {
  // In JSP, this would be ${pageContext.request.contextPath}
  // For standalone HTML testing, use empty string
  if (typeof window.__BASE_PATH !== 'undefined') {
    return window.__BASE_PATH;
  }
  // Detect if we're in a JSP environment via a meta tag
  var baseTag = document.querySelector('meta[name="base-path"]');
  if (baseTag) {
    return baseTag.getAttribute('content') || '';
  }
  return '';
})();

/**
 * Generic AJAX request handler.
 * @param {string} method - HTTP method (GET/POST/PUT/DELETE)
 * @param {string} url - API endpoint path (e.g., "/api/trips")
 * @param {object|null} body - Request body (null for GET/DELETE)
 * @returns {Promise<object>} Parsed JSON response
 */
API.request = function(method, url, body) {
  return new Promise(function(resolve, reject) {
    var xhr = new XMLHttpRequest();
    var fullUrl = API.basePath + url;

    xhr.open(method, fullUrl, true);
    xhr.setRequestHeader('Content-Type', 'application/json; charset=UTF-8');
    xhr.setRequestHeader('Accept', 'application/json');

    xhr.onreadystatechange = function() {
      if (xhr.readyState !== 4) {
        return;
      }

      if (xhr.status === 0) {
        reject(new Error('网络连接失败，请检查网络设置'));
        return;
      }

      var contentType = xhr.getResponseHeader('Content-Type') || '';
      var isJson = contentType.indexOf('application/json') !== -1;

      if (isJson) {
        try {
          var data = JSON.parse(xhr.responseText);
          if (xhr.status >= 200 && xhr.status < 300) {
            resolve(data);
          } else {
            reject(new Error(data.msg || '请求失败 (HTTP ' + xhr.status + ')'));
          }
        } catch (e) {
          reject(new Error('响应解析失败'));
        }
      } else {
        // Non-JSON response (e.g., TXT export)
        if (xhr.status >= 200 && xhr.status < 300) {
          resolve({ __raw: xhr.responseText, __contentType: contentType });
        } else {
          reject(new Error('请求失败 (HTTP ' + xhr.status + ')'));
        }
      }
    };

    xhr.onerror = function() {
      reject(new Error('网络错误，请稍后重试'));
    };

    xhr.ontimeout = function() {
      reject(new Error('请求超时，请稍后重试'));
    };

    xhr.timeout = 60000; // 60s timeout for AI generation

    if (body !== null && body !== undefined) {
      xhr.send(JSON.stringify(body));
    } else {
      xhr.send();
    }
  });
};

/** GET request */
API.get = function(url) {
  return API.request('GET', url, null);
};

/** POST request */
API.post = function(url, body) {
  return API.request('POST', url, body);
};

/** PUT request */
API.put = function(url, body) {
  return API.request('PUT', url, body);
};

/** DELETE request */
API.del = function(url) {
  return API.request('DELETE', url, null);
};

/** Download a file from a URL by creating a temporary link */
API.download = function(url, filename) {
  var fullUrl = API.basePath + url;
  var link = document.createElement('a');
  link.href = fullUrl;
  if (filename) {
    link.download = filename;
  }
  document.body.appendChild(link);
  link.click();
  document.body.removeChild(link);
};

/** Fetch as blob and trigger download (for text export) */
API.downloadBlob = function(url, filename) {
  return new Promise(function(resolve, reject) {
    var xhr = new XMLHttpRequest();
    var fullUrl = API.basePath + url;
    xhr.open('GET', fullUrl, true);
    xhr.responseType = 'blob';
    xhr.onload = function() {
      if (xhr.status >= 200 && xhr.status < 300) {
        var contentType = xhr.getResponseHeader('Content-Type') || '';

        // Bug #7 fix: When the server returns a JSON error (e.g. 404
        // with application/json), do NOT trigger a file download. Instead
        // parse the JSON body and show a Toast error message.
        if (contentType.indexOf('application/json') !== -1) {
          var reader = new FileReader();
          reader.onload = function() {
            try {
              var json = JSON.parse(reader.result);
              Toast.error(json.msg || '导出失败');
              reject(new Error(json.msg || '导出失败'));
            } catch (e) {
              Toast.error('导出失败，服务器返回异常数据');
              reject(new Error('导出失败'));
            }
          };
          reader.onerror = function() {
            Toast.error('导出失败');
            reject(new Error('导出失败'));
          };
          reader.readAsText(xhr.response);
          return;
        }

        var blob = xhr.response;
        var link = document.createElement('a');
        link.href = URL.createObjectURL(blob);
        link.download = filename || 'download.txt';
        document.body.appendChild(link);
        link.click();
        document.body.removeChild(link);
        URL.revokeObjectURL(link.href);
        resolve();
      } else {
        reject(new Error('下载失败'));
      }
    };
    xhr.onerror = function() {
      reject(new Error('网络错误'));
    };
    xhr.send();
  });
};


// -------------------- Toast Notifications --------------------

var Toast = {
  /** @type {HTMLElement|null} */
  _container: null,

  _ensureContainer: function() {
    if (!Toast._container) {
      Toast._container = document.createElement('div');
      Toast._container.className = 'toast-container';
      document.body.appendChild(Toast._container);
    }
    return Toast._container;
  },

  /**
   * Show a toast notification.
   * @param {string} message - Message text
   * @param {string} type - "success" | "error" | "warning" | "info"
   * @param {number} duration - Auto-dismiss ms (0 = manual close only)
   */
  show: function(message, type, duration) {
    type = type || 'info';
    duration = (duration === undefined) ? 3500 : duration;

    var icons = {
      success: '✔',
      error: '✖',
      warning: '⚠',
      info: 'ℹ'
    };

    var container = Toast._ensureContainer();
    var toast = document.createElement('div');
    toast.className = 'toast toast-' + type;

    var icon = document.createElement('span');
    icon.className = 'toast-icon';
    icon.textContent = icons[type] || icons.info;

    var msg = document.createElement('span');
    msg.className = 'toast-msg';
    msg.textContent = message;

    var closeBtn = document.createElement('button');
    closeBtn.className = 'toast-close';
    closeBtn.innerHTML = '&times;';
    closeBtn.onclick = function() {
      Toast._dismiss(toast);
    };

    toast.appendChild(icon);
    toast.appendChild(msg);
    toast.appendChild(closeBtn);
    container.appendChild(toast);

    if (duration > 0) {
      setTimeout(function() {
        Toast._dismiss(toast);
      }, duration);
    }
  },

  _dismiss: function(toast) {
    if (toast._dismissing) return;
    toast._dismissing = true;
    toast.classList.add('toast-removing');
    setTimeout(function() {
      if (toast.parentNode) {
        toast.parentNode.removeChild(toast);
      }
    }, 260);
  },

  success: function(msg) { Toast.show(msg, 'success'); },
  error: function(msg) { Toast.show(msg, 'error', 5000); },
  warning: function(msg) { Toast.show(msg, 'warning', 4000); },
  info: function(msg) { Toast.show(msg, 'info'); }
};


// -------------------- Loading Overlay --------------------

var Loading = {
  _overlay: null,

  _ensureOverlay: function() {
    if (!Loading._overlay) {
      var overlay = document.createElement('div');
      overlay.className = 'loading-overlay';
      overlay.innerHTML =
        '<div>' +
          '<div class="spinner"></div>' +
          '<div class="loading-text">AI正在为您规划行程<span class="loading-dots"></span></div>' +
        '</div>';
      document.body.appendChild(overlay);
      Loading._overlay = overlay;
    }
    return Loading._overlay;
  },

  /**
   * Show loading overlay.
   * @param {string} text - Optional loading message
   */
  show: function(text) {
    var overlay = Loading._ensureOverlay();
    if (text) {
      var textEl = overlay.querySelector('.loading-text');
      if (textEl) {
        textEl.innerHTML = text + '<span class="loading-dots"></span>';
      }
    }
    overlay.classList.add('active');
  },

  /** Hide loading overlay */
  hide: function() {
    if (Loading._overlay) {
      Loading._overlay.classList.remove('active');
    }
  }
};


// -------------------- Confirm Dialog --------------------

var Confirm = {
  _resolve: null,

  /**
   * Show a confirmation dialog.
   * @param {string} title
   * @param {string} message
   * @param {string} confirmText - Confirm button label
   * @param {string} cancelText - Cancel button label
   * @returns {Promise<boolean>}
   */
  show: function(title, message, confirmText, cancelText) {
    var self = this;

    // Bug #4 fix: Reject stale pending confirm dialog to prevent
    // the previous Promise from hanging forever on concurrent calls.
    if (self._resolve) {
      var staleResolve = self._resolve;
      self._resolve = null;
      staleResolve(false);
      // Clean up the leftover overlay DOM
      var leftover = document.querySelector('.modal-overlay');
      if (leftover && leftover.parentNode) {
        leftover.parentNode.removeChild(leftover);
      }
    }

    return new Promise(function(resolve) {
      var overlay = self._createOverlay();
      var modal = document.createElement('div');
      modal.className = 'modal';
      modal.innerHTML =
        '<div class="modal-title">' + self._esc(title) + '</div>' +
        '<div class="modal-body">' + self._esc(message) + '</div>' +
        '<div class="modal-actions">' +
          '<button class="btn btn-secondary modal-cancel-btn">' + self._esc(cancelText || '取消') + '</button>' +
          '<button class="btn btn-danger modal-confirm-btn">' + self._esc(confirmText || '确认') + '</button>' +
        '</div>';
      overlay.appendChild(modal);

      modal.querySelector('.modal-cancel-btn').onclick = function() {
        self._close(overlay, false);
      };
      modal.querySelector('.modal-confirm-btn').onclick = function() {
        self._close(overlay, true);
      };
      overlay.onclick = function(e) {
        if (e.target === overlay) {
          self._close(overlay, false);
        }
      };

      self._resolve = function(result) {
        resolve(result);
      };

      overlay.classList.add('active');
    });
  },

  _createOverlay: function() {
    var existing = document.querySelector('.modal-overlay');
    if (existing) {
      existing.parentNode.removeChild(existing);
    }
    var overlay = document.createElement('div');
    overlay.className = 'modal-overlay';
    document.body.appendChild(overlay);
    return overlay;
  },

  _close: function(overlay, result) {
    overlay.classList.remove('active');
    setTimeout(function() {
      if (overlay.parentNode) {
        overlay.parentNode.removeChild(overlay);
      }
    }, 260);
    if (this._resolve) {
      this._resolve(result);
      this._resolve = null;
    }
  },

  _esc: function(str) {
    if (!str) return '';
    return str.replace(/&/g, '&amp;').replace(/</g, '&lt;').replace(/>/g, '&gt;').replace(/"/g, '&quot;');
  }
};


// -------------------- URL Helpers --------------------

/** Get query parameter value by name */
function getUrlParam(name) {
  var params = new URLSearchParams(window.location.search);
  return params.get(name);
}

/** Build a URL with query parameters */
function buildUrl(base, params) {
  var parts = [];
  for (var key in params) {
    if (params.hasOwnProperty(key) && params[key] !== null && params[key] !== undefined) {
      parts.push(encodeURIComponent(key) + '=' + encodeURIComponent(params[key]));
    }
  }
  return parts.length > 0 ? base + '?' + parts.join('&') : base;
}


// -------------------- Navigation --------------------

/**
 * Initialize the global navigation bar.
 * Call from each page's initialization code.
 */
function initNavigation() {
  var navPlaceholder = document.getElementById('nav-placeholder');
  if (!navPlaceholder) return;

  var currentPage = navPlaceholder.getAttribute('data-page') || '';

  var navHTML =
    '<nav class="nav" id="main-nav">' +
      '<div class="nav-inner">' +
        '<a class="nav-brand" href="' + API.basePath + '/index.jsp">' +
          '<span class="nav-brand-icon">&#9992;</span>' +
          '<span>AI旅行规划</span>' +
        '</a>' +
        '<button class="nav-toggle" id="nav-toggle" aria-label="菜单">' +
          '<span></span><span></span><span></span>' +
        '</button>' +
        '<div class="nav-links" id="nav-links">' +
          '<a class="nav-link' + (currentPage === 'generate' ? ' active' : '') + '" href="' + API.basePath + '/index.jsp">生成行程</a>' +
          '<a class="nav-link' + (currentPage === 'trips' ? ' active' : '') + '" href="' + API.basePath + '/trips.jsp">我的行程</a>' +
          '<a class="nav-link' + (currentPage === 'strategies' || currentPage === 'strategy-detail' ? ' active' : '') + '" href="' + API.basePath + '/strategies.jsp">目的地攻略</a>' +
        '</div>' +
      '</div>' +
    '</nav>';

  navPlaceholder.outerHTML = navHTML;

  // Mobile nav toggle
  var toggle = document.getElementById('nav-toggle');
  var links = document.getElementById('nav-links');
  if (toggle && links) {
    toggle.addEventListener('click', function() {
      toggle.classList.toggle('active');
      links.classList.toggle('active');
    });
  }

  // Scroll shadow
  var nav = document.getElementById('main-nav');
  if (nav) {
    window.addEventListener('scroll', function() {
      if (window.scrollY > 10) {
        nav.classList.add('scrolled');
      } else {
        nav.classList.remove('scrolled');
      }
    });
  }
}


// -------------------- Form Helpers --------------------

/** Validate a form field */
function validateField(input, rules) {
  var value = input.value.trim();
  var errorEl = input.parentNode.querySelector('.form-error-text');

  // Required check
  if (rules.required && value === '') {
    input.classList.add('error');
    if (errorEl) errorEl.style.display = 'block';
    return false;
  }

  // Min/Max for numbers
  if (input.type === 'number') {
    var numVal = parseInt(value, 10);
    if (rules.min !== undefined && numVal < rules.min) {
      input.classList.add('error');
      if (errorEl) errorEl.style.display = 'block';
      return false;
    }
    if (rules.max !== undefined && numVal > rules.max) {
      input.classList.add('error');
      if (errorEl) errorEl.style.display = 'block';
      return false;
    }
  }

  input.classList.remove('error');
  if (errorEl) errorEl.style.display = 'none';
  return true;
}

/** Clear all error states in a form */
function clearFormErrors(form) {
  var inputs = form.querySelectorAll('.form-input.error, .form-select.error');
  inputs.forEach(function(input) {
    input.classList.remove('error');
    var errorEl = input.parentNode.querySelector('.form-error-text');
    if (errorEl) errorEl.style.display = 'none';
  });
}


// -------------------- Itinerary Rendering --------------------

/**
 * Parse a morningJson / afternoonJson / eveningJson string into an object.
 * The JSON structure is: {"attractions": [...], "activities": [...], "tips": "..."}
 * @param {string} jsonStr
 * @returns {{attractions: string[], activities: string[], tips: string}}
 */
function parseTimeSlotJson(jsonStr) {
  try {
    return JSON.parse(jsonStr);
  } catch (e) {
    return { attractions: [], activities: [], tips: '' };
  }
}

/**
 * Render a time slot (morning/afternoon/evening) HTML.
 * @param {object} slot - Parsed time slot {attractions, activities, tips}
 * @param {string} cssClass - CSS class for the slot ("morning"/"afternoon"/"evening")
 * @returns {string} HTML string
 */
function renderTimeSlot(slot, cssClass) {
  var labels = { morning: '上午', afternoon: '下午', evening: '晚上' };
  var icons = { morning: '☀️', afternoon: '⛅', evening: '🌙' };

  var html = '<div class="time-slot ' + cssClass + '">';
  html += '<div class="time-slot-header">';
  html += '<span class="time-slot-icon">' + (icons[cssClass] || '') + '</span>';
  html += '<span class="time-slot-title">' + (labels[cssClass] || '') + '</span>';
  html += '</div>';

  if (slot.attractions && slot.attractions.length > 0) {
    html += '<ul class="time-slot-list">';
    slot.attractions.forEach(function(a) {
      html += '<li>' + escapeHtml(a) + '</li>';
    });
    html += '</ul>';
  }

  if (slot.activities && slot.activities.length > 0) {
    if (slot.attractions && slot.attractions.length > 0) {
      html += '<div style="margin-top:6px;"></div>';
    }
    html += '<ul class="time-slot-list">';
    slot.activities.forEach(function(a) {
      html += '<li style="list-style-type:circle;color:#3b82f6;">' + escapeHtml(a) + '</li>';
    });
    html += '</ul>';
  }

  if (slot.tips) {
    html += '<p class="time-slot-tips">💡 ' + escapeHtml(slot.tips) + '</p>';
  }

  html += '</div>';
  return html;
}

/**
 * Render trip itinerary from API response data.
 * @param {object} tripData - Trip data object from generate or detail response
 * @param {Array} tripDays - Array of trip day objects
 * @returns {string} HTML string for rendering
 */
function renderItinerary(tripData, tripDays) {
  var html = '';

  // Overview
  if (tripData && tripData.itineraryJson) {
    try {
      var itinerary = typeof tripData.itineraryJson === 'string'
        ? JSON.parse(tripData.itineraryJson)
        : tripData.itineraryJson;
      if (itinerary.overview) {
        html += '<div class="overview-banner">';
        html += '<div class="overview-banner-title">行程概览</div>';
        html += '<p class="overview-banner-text">' + escapeHtml(itinerary.overview) + '</p>';
        html += '</div>';
      }
    } catch (e) {
      // Ignore parse errors
    }
  }

  // Days
  if (tripDays && tripDays.length > 0) {
    tripDays.forEach(function(day) {
      html += '<div class="card day-card" data-day-number="' + day.dayNumber + '">';
      html += '<div class="day-card-header">';
      html += '<span class="day-number">' + day.dayNumber + '</span>';
      html += '<span class="day-theme" data-field="theme">' + escapeHtml(day.theme || '') + '</span>';
      if (day.estimatedCost) {
        var costText = typeof day.estimatedCost === 'number'
          ? day.estimatedCost.toFixed(2) + ' 元'
          : day.estimatedCost + ' 元';
        html += '<span class="day-cost" data-field="estimatedCost">¥' + costText + '</span>';
      }
      html += '</div>';

      // Morning
      var morning = parseTimeSlotJson(day.morningJson);
      html += renderTimeSlot(morning, 'morning');

      // Afternoon
      var afternoon = parseTimeSlotJson(day.afternoonJson);
      html += renderTimeSlot(afternoon, 'afternoon');

      // Evening
      var evening = parseTimeSlotJson(day.eveningJson);
      html += renderTimeSlot(evening, 'evening');

      html += '</div>';
    });
  }

  // General tips from itineraryJson
  if (tripData && tripData.itineraryJson) {
    try {
      var itin = typeof tripData.itineraryJson === 'string'
        ? JSON.parse(tripData.itineraryJson)
        : tripData.itineraryJson;
      if (itin.generalTips && itin.generalTips.length > 0) {
        html += '<div class="tips-section">';
        html += '<h3 class="tips-title">通用贴士</h3>';
        html += '<ul class="tips-list">';
        itin.generalTips.forEach(function(tip) {
          html += '<li>' + escapeHtml(tip) + '</li>';
        });
        html += '</ul>';
        html += '</div>';
      }
    } catch (e) {
      // Ignore
    }
  }

  return html;
}

/**
 * Escape HTML entities to prevent XSS.
 * @param {string} str
 * @returns {string}
 */
function escapeHtml(str) {
  if (str === null || str === undefined) return '';
  return String(str)
    .replace(/&/g, '&amp;')
    .replace(/</g, '&lt;')
    .replace(/>/g, '&gt;')
    .replace(/"/g, '&quot;')
    .replace(/'/g, '&#39;');
}

/**
 * Format a date string for display.
 * @param {string} dateStr - ISO date string
 * @returns {string}
 */
function formatDate(dateStr) {
  if (!dateStr) return '';
  try {
    var d = new Date(dateStr);
    if (isNaN(d.getTime())) return dateStr;
    return d.getFullYear() + '-' +
      String(d.getMonth() + 1).padStart(2, '0') + '-' +
      String(d.getDate()).padStart(2, '0') + ' ' +
      String(d.getHours()).padStart(2, '0') + ':' +
      String(d.getMinutes()).padStart(2, '0');
  } catch (e) {
    return dateStr;
  }
}

/** Budget level label mapping */
var BUDGET_LABELS = {
  'budget': '经济型',
  'standard': '标准型',
  'premium': '高端型'
};

function getBudgetLabel(key) {
  return BUDGET_LABELS[key] || key || '未知';
}


// -------------------- Pagination Component --------------------

/**
 * Render pagination controls.
 * @param {number} page - Current page
 * @param {number} total - Total records
 * @param {number} pageSize - Records per page
 * @param {function} onPageChange - Callback when page changes
 * @param {string} containerSelector - CSS selector for the container element
 */
function renderPagination(page, total, pageSize, onPageChange, containerSelector) {
  var container = document.querySelector(containerSelector);
  if (!container) return;

  var totalPages = Math.ceil(total / pageSize);
  if (totalPages <= 1) {
    container.innerHTML = '';
    return;
  }

  var html = '';

  // Previous
  html += '<button class="pagination-btn"' + (page <= 1 ? ' disabled' : '') +
    ' data-page="' + (page - 1) + '">&laquo; 上一页</button>';

  // Page numbers
  var startPage = Math.max(1, page - 2);
  var endPage = Math.min(totalPages, page + 2);

  if (startPage > 1) {
    html += '<button class="pagination-btn" data-page="1">1</button>';
    if (startPage > 2) {
      html += '<span class="pagination-btn" style="cursor:default;border:none;">...</span>';
    }
  }

  for (var i = startPage; i <= endPage; i++) {
    html += '<button class="pagination-btn' + (i === page ? ' pagination-active' : '') + '"' +
      (i === page ? ' disabled' : '') + ' data-page="' + i + '">' + i + '</button>';
  }

  if (endPage < totalPages) {
    if (endPage < totalPages - 1) {
      html += '<span class="pagination-btn" style="cursor:default;border:none;">...</span>';
    }
    html += '<button class="pagination-btn" data-page="' + totalPages + '">' + totalPages + '</button>';
  }

  // Next
  html += '<button class="pagination-btn"' + (page >= totalPages ? ' disabled' : '') +
    ' data-page="' + (page + 1) + '">下一页 &raquo;</button>';

  // Info
  html += '<span class="pagination-info">共' + total + '条</span>';

  container.innerHTML = html;

  // Bind events
  container.querySelectorAll('.pagination-btn[data-page]').forEach(function(btn) {
    if (!btn.disabled) {
      btn.addEventListener('click', function() {
        var newPage = parseInt(btn.getAttribute('data-page'), 10);
        if (newPage !== page) {
          onPageChange(newPage);
        }
      });
    }
  });
}


// -------------------- Initialization --------------------

/** Document ready handler */
function onReady(fn) {
  if (document.readyState === 'loading') {
    document.addEventListener('DOMContentLoaded', fn);
  } else {
    fn();
  }
}
