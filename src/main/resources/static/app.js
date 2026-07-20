// DigiSales Portal Frontend Application Logic

// API Endpoints
const API_ORDERS = '/api/v1/orders';
const API_PRODUCTS = '/api/v1/products';

// Global state
let currentProductId = null;
let currentProductName = '';
let currentProductPrice = 0.00;

// On Page Load
document.addEventListener('DOMContentLoaded', () => {
    loadProducts();
    loadDashboardAnalytics();
});

// Tab Navigation Control
function switchTab(tabId) {
    // Hide all sections
    document.querySelectorAll('.page-section').forEach(section => {
        section.classList.remove('active');
    });
    
    // Deactivate all tab buttons
    document.querySelectorAll('.tab-btn').forEach(btn => {
        btn.classList.remove('active');
    });
    
    // Show target section & activate button
    document.getElementById(tabId).classList.add('active');
    
    // Find active tab button by search of its onclick attribute
    const btn = Array.from(document.querySelectorAll('.tab-btn')).find(b => b.getAttribute('onclick').includes(tabId));
    if (btn) btn.classList.add('active');

    // Special behavior per tab
    if (tabId === 'admin-tab') {
        loadDashboardAnalytics();
    }
}

// Fetch products from backend and render catalog
async function loadProducts() {
    const catalogContainer = document.getElementById('productsCatalog');
    try {
        const response = await fetch(API_PRODUCTS);
        if (!response.ok) throw new Error('Failed to fetch catalog.');
        const products = await response.json();
        
        if (products.length === 0) {
            catalogContainer.innerHTML = `<div style="grid-column: 1/-1; text-align: center; padding: 3rem; color: var(--text-secondary);">No products available in the database catalog. Use Admin Panel to register products!</div>`;
            return;
        }

        catalogContainer.innerHTML = products.map(product => `
            <div class="product-card">
                <div>
                    <div class="product-icon-wrap">
                        <svg width="24" height="24" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round">
                            <path d="M12 22s8-4 8-10V5l-8-3-8 3v7c0 6 8 10 8 10z"/>
                        </svg>
                    </div>
                    <h3 class="product-name">${escapeHtml(product.name)}</h3>
                    <p class="product-desc">Gain instant access to download binaries, documentation, and support licensing keys for this package.</p>
                </div>
                <div class="product-footer">
                    <div class="product-price">${parseFloat(product.price).toFixed(2)}</div>
                    <button class="btn btn-primary" onclick="openCheckoutModal(${product.id}, '${escapeJsString(product.name)}', ${product.price})">
                        Buy Now
                    </button>
                </div>
            </div>
        `).join('');
    } catch (error) {
        console.error(error);
        catalogContainer.innerHTML = `<div style="grid-column: 1/-1; text-align: center; padding: 3rem; color: var(--danger);">Error connecting to API server. Please check backend.</div>`;
        showToast('Error loading products catalog', 'error');
    }
}

// Checkout Modal handlers
function openCheckoutModal(productId, productName, price) {
    currentProductId = productId;
    currentProductName = productName;
    currentProductPrice = price;
    
    document.getElementById('checkoutProductTitle').innerText = productName;
    document.getElementById('checkoutProductPrice').innerText = `$${parseFloat(price).toFixed(2)}`;
    
    // Reset steps
    document.querySelectorAll('.checkout-step').forEach(step => step.classList.remove('active'));
    document.getElementById('step-email').classList.add('active');
    document.getElementById('custEmail').value = '';
    
    // Open Overlay
    document.getElementById('checkoutModal').classList.add('active');
}

function closeCheckoutModal() {
    document.getElementById('checkoutModal').classList.remove('active');
    currentProductId = null;
}

function proceedToPaymentStep() {
    const email = document.getElementById('custEmail').value;
    if (!email || !validateEmailFormat(email)) {
        showToast('Please enter a valid email address.', 'error');
        return;
    }
    
    // Move to step 2 (card details)
    document.getElementById('step-email').classList.remove('active');
    document.getElementById('step-payment').classList.add('active');
}

// Simulated Stripe Payment Intent generation & checkout completion
async function completePaymentCheckout() {
    const email = document.getElementById('custEmail').value;
    const btn = document.getElementById('btnProcessPayment');
    
    btn.disabled = true;
    btn.innerHTML = `
        <svg class="spinner" viewBox="0 0 50 50" style="margin-right: 0.5rem;"><circle class="path" cx="25" cy="25" r="20" fill="none" stroke-width="5"></circle></svg>
        Authorizing Stripe Payment...
    `;
    
    try {
        // Step 1: Create payment intent client secret
        const intentResponse = await fetch(`${API_ORDERS}/create-payment-intent`, {
            method: 'POST',
            headers: { 'Content-Type': 'application/json' },
            body: JSON.stringify({ productId: currentProductId })
        });
        
        if (!intentResponse.ok) throw new Error('Stripe authentication failed.');
        const intentData = await intentResponse.json();
        const clientSecret = intentData.clientSecret;
        
        // Simulate a slight network lag for realistic visual premium feel
        await new Promise(resolve => setTimeout(resolve, 1500));
        
        // Step 2: Confirm checkout order and generate license key
        const confirmResponse = await fetch(`${API_ORDERS}/confirm-order`, {
            method: 'POST',
            headers: { 'Content-Type': 'application/json' },
            body: JSON.stringify({
                productId: currentProductId,
                email: email,
                paymentIntentId: clientSecret // Using secret/intent ID for tracking
            })
        });
        
        if (!confirmResponse.ok) throw new Error('Order verification failed.');
        const orderData = await confirmResponse.json();
        
        // Render generated license key
        document.getElementById('generatedKeyDisplay').innerText = orderData.keyString;
        
        // Pre-fill validation field for helper convenience
        document.getElementById('licenseKeyInput').value = orderData.keyString;
        
        // Move to step 3 (success)
        document.getElementById('step-payment').classList.remove('active');
        document.getElementById('step-success').classList.add('active');
        showToast('Payment successful & License Key generated!', 'success');
        
        // Refresh admin statistics and products catalog logs in background
        loadDashboardAnalytics();
    } catch (error) {
        console.error(error);
        showToast(error.message || 'Payment failed. Please try again.', 'error');
    } finally {
        btn.disabled = false;
        btn.innerText = 'Authorize & Complete Checkout';
    }
}

// Clipboard copy helper
function copyGeneratedKey() {
    const key = document.getElementById('generatedKeyDisplay').innerText;
    navigator.clipboard.writeText(key).then(() => {
        showToast('License Key copied to clipboard!', 'success');
    }).catch(err => {
        showToast('Failed to copy to clipboard.', 'error');
    });
}

function goToDownloadsTab() {
    closeCheckoutModal();
    switchTab('validate-tab');
}

// License Verification handler
async function verifyLicenseKey() {
    const keyInput = document.getElementById('licenseKeyInput').value.trim();
    const alertBox = document.getElementById('validationAlert');
    const placeholder = document.getElementById('downloadPlaceholder');
    const details = document.getElementById('downloadDetails');
    
    if (!keyInput) {
        showToast('Please enter a license key to verify.', 'info');
        return;
    }
    
    alertBox.style.display = 'none';
    
    try {
        const response = await fetch(`${API_ORDERS}/validate?key=${encodeURIComponent(keyInput)}`);
        if (!response.ok) throw new Error('API server returned error.');
        const data = await response.json();
        
        if (data.valid) {
            alertBox.className = 'validation-indicator valid';
            alertBox.innerHTML = `
                <svg width="24" height="24" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.5" stroke-linecap="round" stroke-linejoin="round"><polyline points="20 6 9 17 4 12"/></svg>
                <div>
                    <strong>Valid Key!</strong> License is active and active downloads are unlocked.
                </div>
            `;
            
            // Populate download details card
            // Let's fetch details by reading admin dashboard logs in background or simulate details mapping since validate API only returns valid state
            // To get product name/email securely, we can fetch redirect URL metadata or we'll fetch from analytics payload
            const analyticsResponse = await fetch(`${API_ORDERS}/admin/analytics`);
            const analytics = await analyticsResponse.json();
            const matchingKey = (analytics.licenseKeys || []).find(k => k.keyString === keyInput);
            
            if (matchingKey) {
                document.getElementById('assetProductName').innerText = matchingKey.product ? matchingKey.product.name : 'Unknown Product';
                document.getElementById('assetCustomerEmail').innerText = matchingKey.customerEmail;
                document.getElementById('assetLicenseKey').innerText = matchingKey.keyString;
                
                if (matchingKey.expiryDate) {
                    const expiry = new Date(matchingKey.expiryDate);
                    document.getElementById('assetExpiry').innerText = expiry.toLocaleDateString() + ' ' + expiry.toLocaleTimeString();
                } else {
                    document.getElementById('assetExpiry').innerText = 'No Expiration';
                }
            } else {
                document.getElementById('assetProductName').innerText = 'Premium Digital Product Bundle';
                document.getElementById('assetCustomerEmail').innerText = 'Registered User';
                document.getElementById('assetLicenseKey').innerText = keyInput;
                document.getElementById('assetExpiry').innerText = '30 Days Remaining';
            }
            
            // Unlock download controls
            placeholder.style.display = 'none';
            details.style.display = 'block';
            showToast('Key validated. Downloads unlocked.', 'success');
        } else {
            alertBox.className = 'validation-indicator invalid';
            alertBox.innerHTML = `
                <svg width="24" height="24" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.5" stroke-linecap="round" stroke-linejoin="round"><circle cx="12" cy="12" r="10"/><line x1="15" y1="9" x2="9" y2="15"/><line x1="9" y1="9" x2="15" y2="15"/></svg>
                <div>
                    <strong>Invalid License!</strong> Key is either inactive, expired, or doesn't exist in registry.
                </div>
            `;
            
            // Lock download controls
            placeholder.style.display = 'block';
            details.style.display = 'none';
            showToast('Invalid license verification failed.', 'error');
        }
    } catch (error) {
        console.error(error);
        showToast('Error validating license key.', 'error');
    }
}

// Secure product download handler with interactive loader simulation
async function initiateSecureDownload() {
    const key = document.getElementById('licenseKeyInput').value.trim();
    const progressWrap = document.getElementById('downloadProgressWrap');
    const progressBar = document.getElementById('downloadProgressBar');
    const progressText = document.getElementById('progressText');
    
    progressWrap.style.display = 'block';
    progressBar.style.width = '0%';
    progressText.innerText = '0%';
    
    try {
        // Fetch secure URL from backend
        const response = await fetch(`${API_ORDERS}/download?key=${encodeURIComponent(key)}`);
        if (!response.ok) throw new Error('Secure download URL retrieval rejected.');
        const data = await response.json();
        
        const downloadUrl = data.downloadUrl;
        
        // Run simulated decryption loader bar
        let progress = 0;
        const interval = setInterval(() => {
            progress += 5;
            progressBar.style.width = `${progress}%`;
            progressText.innerText = `${progress}%`;
            
            if (progress >= 100) {
                clearInterval(interval);
                setTimeout(() => {
                    // Trigger actual file download
                    window.location.href = downloadUrl;
                    progressWrap.style.display = 'none';
                    showToast('Product bundle downloaded successfully!', 'success');
                }, 400);
            }
        }, 80);
    } catch (error) {
        console.error(error);
        progressWrap.style.display = 'none';
        showToast('Download rejected: license validation failure.', 'error');
    }
}

// Admin Dashboard data loader
async function loadDashboardAnalytics() {
    try {
        const response = await fetch(`${API_ORDERS}/admin/analytics`);
        if (!response.ok) throw new Error('Analytics retrieval failed.');
        const data = await response.json();
        
        // Populate stats cards
        document.getElementById('metricRevenue').innerText = `$${parseFloat(data.totalRevenue || 0).toFixed(2)}`;
        document.getElementById('metricSalesCount').innerText = data.totalSalesCount || 0;
        document.getElementById('metricActiveKeys').innerText = data.activeKeysCount || 0;
        document.getElementById('metricExpiredKeys').innerText = data.expiredKeysCount || 0;
        
        // Populate License Keys Registry log table
        const tbody = document.getElementById('adminKeysTable');
        const keys = data.licenseKeys || [];
        
        if (keys.length === 0) {
            tbody.innerHTML = `<tr><td colspan="4" style="text-align: center; color: var(--text-secondary); padding: 2rem;">No logs generated yet. Perform a checkout first.</td></tr>`;
            return;
        }
        
        tbody.innerHTML = keys.map(key => {
            const statusBadge = key.active 
                ? '<span class="badge badge-active">Active</span>' 
                : '<span class="badge badge-expired">Expired</span>';
            const prodName = key.product ? key.product.name : 'Unknown Product';
            return `
                <tr>
                    <td style="font-family: monospace; font-weight: 600;">${escapeHtml(key.keyString)}</td>
                    <td>${escapeHtml(prodName)}</td>
                    <td>${escapeHtml(key.customerEmail)}</td>
                    <td>${statusBadge}</td>
                </tr>
            `;
        }).join('');
    } catch (error) {
        console.error(error);
    }
}

// Create new product form submit handler (Admin Panel)
async function createNewProduct(event) {
    event.preventDefault();
    const name = document.getElementById('prodName').value;
    const price = parseFloat(document.getElementById('prodPrice').value);
    
    try {
        const response = await fetch(API_PRODUCTS, {
            method: 'POST',
            headers: { 'Content-Type': 'application/json' },
            body: JSON.stringify({ name: name, price: price })
        });
        
        if (!response.ok) throw new Error('Failed to register product.');
        
        showToast(`Product "${name}" registered successfully!`, 'success');
        document.getElementById('newProductForm').reset();
        
        // Refresh catalog view and analytics metrics
        loadProducts();
        loadDashboardAnalytics();
    } catch (error) {
        console.error(error);
        showToast('Error registering product.', 'error');
    }
}

// Trigger License Expiry Check cron job manually
async function triggerManualCronCheck() {
    try {
        const response = await fetch(`${API_ORDERS}/admin/trigger-expiry`, {
            method: 'POST'
        });
        
        if (!response.ok) throw new Error('Cron execution failure.');
        const data = await response.json();
        
        showToast('License Expiry Cron executed successfully.', 'success');
        
        // Refresh stats
        loadDashboardAnalytics();
    } catch (error) {
        console.error(error);
        showToast('Failed to execute Expiry Cron.', 'error');
    }
}

// Toast Popup utilities
function showToast(message, type = 'success') {
    const toast = document.getElementById('toastBox');
    const icon = document.getElementById('toastIcon');
    const msgSpan = document.getElementById('toastMessage');
    
    // Set text
    msgSpan.innerText = message;
    
    // Set style and icon
    toast.className = 'toast show';
    if (type === 'success') {
        toast.classList.add('toast-success');
        icon.innerHTML = `<svg width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="var(--success)" stroke-width="2.5" stroke-linecap="round" stroke-linejoin="round"><polyline points="20 6 9 17 4 12"/></svg>`;
    } else if (type === 'error') {
        toast.classList.add('toast-error');
        icon.innerHTML = `<svg width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="var(--danger)" stroke-width="2.5" stroke-linecap="round" stroke-linejoin="round"><circle cx="12" cy="12" r="10"/><line x1="15" y1="9" x2="9" y2="15"/><line x1="9" y1="9" x2="15" y2="15"/></svg>`;
    } else {
        toast.classList.add('toast-info');
        icon.innerHTML = `<svg width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="var(--secondary)" stroke-width="2.5" stroke-linecap="round" stroke-linejoin="round"><circle cx="12" cy="12" r="10"/><line x1="12" y1="16" x2="12" y2="12"/><line x1="12" y1="8" x2="12.01" y2="8"/></svg>`;
    }
    
    // Hide toast after 3 seconds
    setTimeout(() => {
        toast.classList.remove('show');
    }, 3500);
}

// Helper: Validation check format
function validateEmailFormat(email) {
    const re = /^[^\s@]+@[^\s@]+\.[^\s@]+$/;
    return re.test(email);
}

// Helper: Sanitization security escaping
function escapeHtml(str) {
    return str.replace(/&/g, "&amp;").replace(/</g, "&lt;").replace(/>/g, "&gt;").replace(/"/g, "&quot;").replace(/'/g, "&#039;");
}

function escapeJsString(str) {
    return str.replace(/\\/g, '\\\\').replace(/'/g, "\\'").replace(/"/g, '\\"');
}