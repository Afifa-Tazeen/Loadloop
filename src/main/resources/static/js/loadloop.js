/**
 * LoadLoop Client-Side Interactivity & Validation
 */
document.addEventListener('DOMContentLoaded', () => {
    if (window.lucide) {
        lucide.createIcons();
    }

    initMobileNavigation();
    initAnimatedCounters();
    initRegistrationToggle();
    initDistanceEstimator();
    initFormValidation();
    initNotificationActions();
});

function initMobileNavigation() {
    const toggle = document.getElementById('mobileNavToggle');
    const navLinks = document.getElementById('primaryNavLinks');
    const sidebar = document.getElementById('dashboardSidebar');

    if (toggle) {
        toggle.addEventListener('click', () => {
            if (sidebar) {
                sidebar.classList.toggle('open');
            }
            if (navLinks) {
                navLinks.classList.toggle('open');
            }
        });
    }
}

function initAnimatedCounters() {
    const counters = document.querySelectorAll('[data-counter]');
    if (!counters.length) return;

    const animateCounter = (el) => {
        const target = parseFloat(el.dataset.counter || '0');
        const suffix = el.dataset.suffix || '';
        const prefix = el.dataset.prefix || '';
        const decimals = parseInt(el.dataset.decimals || '0', 10);
        const duration = 1100;
        const start = performance.now();

        const step = (now) => {
            const elapsed = Math.min((now - start) / duration, 1);
            const eased = 1 - Math.pow(1 - elapsed, 3);
            const value = target * eased;
            el.textContent = prefix + value.toLocaleString('en-IN', {
                minimumFractionDigits: decimals,
                maximumFractionDigits: decimals
            }) + suffix;
            if (elapsed < 1) {
                requestAnimationFrame(step);
            }
        };
        requestAnimationFrame(step);
    };

    if ('IntersectionObserver' in window) {
        const observer = new IntersectionObserver((entries, obs) => {
            entries.forEach(entry => {
                if (entry.isIntersecting) {
                    animateCounter(entry.target);
                    obs.unobserve(entry.target);
                }
            });
        }, { threshold: 0.2 });
        counters.forEach(c => observer.observe(c));
    } else {
        counters.forEach(animateCounter);
    }
}

function initRegistrationToggle() {
    const roleRadios = document.querySelectorAll('input[name="role"]');
    const truckFields = document.getElementById('truckOwnerFields');
    const businessFields = document.getElementById('businessOwnerFields');
    if (!roleRadios.length || !truckFields || !businessFields) return;

    const syncRoleUI = () => {
        const selected = document.querySelector('input[name="role"]:checked');
        const isTruck = !selected || selected.value === 'TRUCK_OWNER';
        truckFields.style.display = isTruck ? 'block' : 'none';
        businessFields.style.display = isTruck ? 'none' : 'block';

        const regInput = document.getElementById('registrationNumber');
        const companyInput = document.getElementById('companyName');
        if (regInput) regInput.required = isTruck;
        if (companyInput) companyInput.required = !isTruck;
    };

    roleRadios.forEach(r => r.addEventListener('change', syncRoleUI));
    syncRoleUI();
}

function initDistanceEstimator() {
    const pickupInput = document.getElementById('pickupLocation');
    const destInput = document.getElementById('destination');
    const distInput = document.getElementById('distanceKm');
    const previewEl = document.getElementById('ecoPreviewText');
    const estimateBtn = document.getElementById('estimateDistanceBtn');

    if (!pickupInput || !destInput || !distInput) return;

    const runEstimate = async (forceOverwrite) => {
        const pickup = pickupInput.value.trim();
        const dest = destInput.value.trim();
        if (pickup.length < 2 || dest.length < 2) return;

        try {
            const res = await fetch(`/api/loads/estimate-distance?pickup=${encodeURIComponent(pickup)}&destination=${encodeURIComponent(dest)}`);
            if (!res.ok) return;
            const data = await res.json();
            if (forceOverwrite || !distInput.value) {
                distInput.value = data.distanceKm;
            }
            if (previewEl) {
                previewEl.textContent = `Est. ${data.distanceKm} km route • Saves ~${data.fuelSavedLiters} L diesel & ${data.co2SavedKg} kg CO₂`;
            }
        } catch (err) {
            console.debug('Distance estimate skipped:', err);
        }
    };

    if (estimateBtn) {
        estimateBtn.addEventListener('click', () => runEstimate(true));
    }
    destInput.addEventListener('blur', () => runEstimate(false));
}

function initFormValidation() {
    const postForm = document.getElementById('postLoadForm');
    if (postForm) {
        postForm.addEventListener('submit', (e) => {
            const pickup = document.getElementById('pickupLocation').value.trim();
            const dest = document.getElementById('destination').value.trim();
            const weight = parseFloat(document.getElementById('goodsWeightTons').value);
            const payment = parseFloat(document.getElementById('expectedPayment').value);
            const dateVal = document.getElementById('pickupDate').value;

            const errors = [];
            if (pickup.length < 2) errors.push('Pickup location must be at least 2 characters.');
            if (dest.length < 2) errors.push('Destination must be at least 2 characters.');
            if (pickup.toLowerCase() === dest.toLowerCase()) errors.push('Pickup and destination cannot be the same city.');
            if (isNaN(weight) || weight < 0.1 || weight > 80) errors.push('Goods weight must be between 0.1 and 80 tons.');
            if (isNaN(payment) || payment < 500) errors.push('Expected payment must be at least ₹500.');
            if (!dateVal) errors.push('Please select a valid pickup date.');

            if (errors.length > 0) {
                e.preventDefault();
                showClientError('postLoadClientError', errors.join(' '));
            }
        });
    }

    const regForm = document.getElementById('registerForm');
    if (regForm) {
        regForm.addEventListener('submit', (e) => {
            const pw = document.getElementById('password').value;
            const confirmPw = document.getElementById('confirmPassword').value;
            if (pw.length < 6) {
                e.preventDefault();
                showClientError('registerClientError', 'Password must be at least 6 characters.');
            } else if (pw !== confirmPw) {
                e.preventDefault();
                showClientError('registerClientError', 'Passwords do not match.');
            }
        });
    }
}

function showClientError(boxId, message) {
    const box = document.getElementById(boxId);
    if (!box) {
        alert(message);
        return;
    }
    box.textContent = message;
    box.style.display = 'flex';
    box.scrollIntoView({ behavior: 'smooth', block: 'center' });
}

function initNotificationActions() {
    const csrfToken = document.querySelector('meta[name="_csrf"]')?.getAttribute('content');
    const csrfHeader = document.querySelector('meta[name="_csrf_header"]')?.getAttribute('content');

    const headers = { 'Content-Type': 'application/json' };
    if (csrfToken && csrfHeader) {
        headers[csrfHeader] = csrfToken;
    }

    document.querySelectorAll('[data-mark-read]').forEach(btn => {
        btn.addEventListener('click', async () => {
            const id = btn.dataset.markRead;
            const res = await fetch(`/api/notifications/${id}/read`, { method: 'POST', headers });
            if (res.ok) {
                const data = await res.json();
                const item = btn.closest('.notif-item');
                if (item) item.classList.remove('unread');
                btn.remove();
                document.querySelectorAll('.js-unread-count').forEach(el => {
                    el.textContent = data.unreadCount;
                });
            }
        });
    });

    const markAllBtn = document.getElementById('markAllReadBtn');
    if (markAllBtn) {
        markAllBtn.addEventListener('click', async () => {
            const res = await fetch('/api/notifications/read-all', { method: 'POST', headers });
            if (res.ok) {
                document.querySelectorAll('.notif-item.unread').forEach(item => item.classList.remove('unread'));
                document.querySelectorAll('[data-mark-read]').forEach(b => b.remove());
                document.querySelectorAll('.js-unread-count').forEach(el => {
                    el.textContent = '0';
                });
            }
        });
    }
}
