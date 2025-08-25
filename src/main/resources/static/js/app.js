// List View Application JavaScript

class ListViewApp {
    constructor() {
        this.currentPage = 0;
        this.pageSize = 10;
        this.sortBy = 'id';
        this.sortDirection = 'asc';
        this.searchFilters = {};
        this.baseUrl = '/api';
        
        this.init();
    }
    
    init() {
        this.setupEventListeners();
        this.loadItems();
        this.loadStatistics();
    }
    
    setupEventListeners() {
        // Search and filter events
        document.getElementById('searchBtn').addEventListener('click', () => this.handleSearch());
        document.getElementById('clearBtn').addEventListener('click', () => this.clearFilters());
        
        // Pagination and sorting
        document.getElementById('pageSize').addEventListener('change', () => {
            this.pageSize = parseInt(document.getElementById('pageSize').value);
            this.currentPage = 0;
            this.loadItems();
        });
        
        document.getElementById('sortBy').addEventListener('change', () => {
            this.sortBy = document.getElementById('sortBy').value;
            this.loadItems();
        });
        
        document.getElementById('sortDirection').addEventListener('change', () => {
            this.sortDirection = document.getElementById('sortDirection').value;
            this.loadItems();
        });
        
        // Modal events
        document.getElementById('saveItemBtn').addEventListener('click', () => this.saveItem());
        document.getElementById('statsBtn').addEventListener('click', () => this.loadStatistics());
        document.getElementById('batchBtn').addEventListener('click', () => this.showBatchModal());
        document.getElementById('startBatchJobBtn').addEventListener('click', () => this.startBatchJob());
        
        // Form validation
        document.getElementById('itemForm').addEventListener('submit', (e) => {
            e.preventDefault();
            this.saveItem();
        });
        
        // Enter key search
        ['searchName', 'searchDescription'].forEach(id => {
            document.getElementById(id).addEventListener('keypress', (e) => {
                if (e.key === 'Enter') {
                    this.handleSearch();
                }
            });
        });
    }
    
    async loadItems() {
        this.showLoading(true);
        
        try {
            const params = new URLSearchParams({
                page: this.currentPage,
                size: this.pageSize,
                sort: this.sortBy,
                direction: this.sortDirection,
                ...this.searchFilters
            });
            
            const endpoint = Object.keys(this.searchFilters).length > 0 ? 'search' : '';
            const response = await fetch(`${this.baseUrl}/items/${endpoint}?${params}`);
            
            if (!response.ok) {
                throw new Error(`HTTP error! status: ${response.status}`);
            }
            
            const data = await response.json();
            this.renderItems(data);
            this.renderPagination(data);
            
        } catch (error) {
            console.error('Error loading items:', error);
            this.showToast('Error loading items: ' + error.message, 'error');
            this.showNoResults();
        } finally {
            this.showLoading(false);
        }
    }
    
    renderItems(data) {
        const tbody = document.getElementById('itemsTableBody');
        const container = document.getElementById('itemsTableContainer');
        const noResults = document.getElementById('noResults');
        
        if (!data.items || data.items.length === 0) {
            this.showNoResults();
            return;
        }
        
        tbody.innerHTML = '';
        
        data.items.forEach(item => {
            const row = this.createItemRow(item);
            tbody.appendChild(row);
        });
        
        container.style.display = 'block';
        noResults.style.display = 'none';
        
        // Add fade-in animation
        container.classList.add('fade-in');
    }
    
    createItemRow(item) {
        const row = document.createElement('tr');
        
        row.innerHTML = `
            <td>${item.id}</td>
            <td class="fw-semibold">${this.escapeHtml(item.name)}</td>
            <td class="text-truncate" style="max-width: 200px;" title="${this.escapeHtml(item.description || '')}">${this.escapeHtml(item.description || 'N/A')}</td>
            <td><span class="status-badge status-${item.status.toLowerCase()}">${item.status}</span></td>
            <td class="text-muted">${this.formatDate(item.createdDate)}</td>
            <td class="text-muted">${this.formatDate(item.updatedDate)}</td>
            <td>
                <div class="btn-group btn-group-sm" role="group">
                    <button type="button" class="btn btn-outline-primary" onclick="app.editItem(${item.id})" title="Edit">
                        <i class="bi bi-pencil"></i>
                    </button>
                    <button type="button" class="btn btn-outline-danger" onclick="app.deleteItem(${item.id})" title="Delete">
                        <i class="bi bi-trash"></i>
                    </button>
                </div>
            </td>
        `;
        
        return row;
    }
    
    renderPagination(data) {
        const container = document.getElementById('paginationContainer');
        const pagination = document.getElementById('pagination');
        
        if (data.totalPages <= 1) {
            container.style.display = 'none';
            return;
        }
        
        container.style.display = 'block';
        pagination.innerHTML = '';
        
        // Previous button
        const prevLi = document.createElement('li');
        prevLi.className = `page-item ${!data.hasPrevious ? 'disabled' : ''}`;
        prevLi.innerHTML = `<a class="page-link" href="#" onclick="app.changePage(${data.currentPage - 1})">Previous</a>`;
        pagination.appendChild(prevLi);
        
        // Page numbers
        const startPage = Math.max(0, data.currentPage - 2);
        const endPage = Math.min(data.totalPages - 1, data.currentPage + 2);
        
        for (let i = startPage; i <= endPage; i++) {
            const li = document.createElement('li');
            li.className = `page-item ${i === data.currentPage ? 'active' : ''}`;
            li.innerHTML = `<a class="page-link" href="#" onclick="app.changePage(${i})">${i + 1}</a>`;
            pagination.appendChild(li);
        }
        
        // Next button
        const nextLi = document.createElement('li');
        nextLi.className = `page-item ${!data.hasNext ? 'disabled' : ''}`;
        nextLi.innerHTML = `<a class="page-link" href="#" onclick="app.changePage(${data.currentPage + 1})">Next</a>`;
        pagination.appendChild(nextLi);
    }
    
    changePage(page) {
        this.currentPage = page;
        this.loadItems();
    }
    
    handleSearch() {
        this.searchFilters = {};
        
        const name = document.getElementById('searchName').value.trim();
        const description = document.getElementById('searchDescription').value.trim();
        const status = document.getElementById('filterStatus').value;
        
        if (name) this.searchFilters.name = name;
        if (description) this.searchFilters.description = description;
        if (status) this.searchFilters.status = status;
        
        this.currentPage = 0;
        this.loadItems();
    }
    
    clearFilters() {
        document.getElementById('searchName').value = '';
        document.getElementById('searchDescription').value = '';
        document.getElementById('filterStatus').value = '';
        document.getElementById('sortBy').value = 'id';
        document.getElementById('sortDirection').value = 'asc';
        
        this.searchFilters = {};
        this.sortBy = 'id';
        this.sortDirection = 'asc';
        this.currentPage = 0;
        
        this.loadItems();
    }
    
    async loadStatistics() {
        try {
            const response = await fetch(`${this.baseUrl}/items/stats`);
            const stats = await response.json();
            this.renderStatistics(stats);
        } catch (error) {
            console.error('Error loading statistics:', error);
        }
    }
    
    renderStatistics(stats) {
        const container = document.getElementById('statsCards');
        container.innerHTML = '';
        
        const statusConfig = {
            active: { icon: 'check-circle', label: 'Active' },
            pending: { icon: 'clock', label: 'Pending' },
            completed: { icon: 'check-square', label: 'Completed' },
            inactive: { icon: 'pause-circle', label: 'Inactive' },
            archived: { icon: 'archive', label: 'Archived' }
        };
        
        Object.entries(stats).forEach(([status, count]) => {
            const config = statusConfig[status];
            if (config) {
                const card = document.createElement('div');
                card.className = 'col-md-2 col-sm-4 col-6 mb-3';
                card.innerHTML = `
                    <div class="stats-card ${status}">
                        <i class="bi bi-${config.icon} display-6"></i>
                        <div class="h3 mb-0">${count}</div>
                        <div class="small">${config.label}</div>
                    </div>
                `;
                container.appendChild(card);
            }
        });
    }
    
    showAddItemModal() {
        document.getElementById('modalTitle').textContent = 'Add New Item';
        document.getElementById('itemForm').reset();
        document.getElementById('itemId').value = '';
        
        const modal = new bootstrap.Modal(document.getElementById('addItemModal'));
        modal.show();
    }
    
    async editItem(id) {
        try {
            const response = await fetch(`${this.baseUrl}/items/${id}`);
            const item = await response.json();
            
            document.getElementById('modalTitle').textContent = 'Edit Item';
            document.getElementById('itemId').value = item.id;
            document.getElementById('itemName').value = item.name;
            document.getElementById('itemDescription').value = item.description || '';
            document.getElementById('itemStatus').value = item.status;
            
            const modal = new bootstrap.Modal(document.getElementById('addItemModal'));
            modal.show();
            
        } catch (error) {
            console.error('Error loading item:', error);
            this.showToast('Error loading item: ' + error.message, 'error');
        }
    }
    
    async saveItem() {
        const form = document.getElementById('itemForm');
        
        if (!form.checkValidity()) {
            form.classList.add('was-validated');
            return;
        }
        
        const itemData = {
            name: document.getElementById('itemName').value,
            description: document.getElementById('itemDescription').value,
            status: document.getElementById('itemStatus').value
        };
        
        const id = document.getElementById('itemId').value;
        const isEdit = !!id;
        
        try {
            const response = await fetch(`${this.baseUrl}/items${isEdit ? `/${id}` : ''}`, {
                method: isEdit ? 'PUT' : 'POST',
                headers: {
                    'Content-Type': 'application/json',
                },
                body: JSON.stringify(itemData)
            });
            
            if (!response.ok) {
                throw new Error(`HTTP error! status: ${response.status}`);
            }
            
            const modal = bootstrap.Modal.getInstance(document.getElementById('addItemModal'));
            modal.hide();
            
            this.showToast(`Item ${isEdit ? 'updated' : 'created'} successfully!`, 'success');
            this.loadItems();
            this.loadStatistics();
            
        } catch (error) {
            console.error('Error saving item:', error);
            this.showToast('Error saving item: ' + error.message, 'error');
        }
    }
    
    async deleteItem(id) {
        if (!confirm('Are you sure you want to delete this item?')) {
            return;
        }
        
        try {
            const response = await fetch(`${this.baseUrl}/items/${id}`, {
                method: 'DELETE'
            });
            
            if (!response.ok) {
                throw new Error(`HTTP error! status: ${response.status}`);
            }
            
            this.showToast('Item deleted successfully!', 'success');
            this.loadItems();
            this.loadStatistics();
            
        } catch (error) {
            console.error('Error deleting item:', error);
            this.showToast('Error deleting item: ' + error.message, 'error');
        }
    }
    
    showBatchModal() {
        const modal = new bootstrap.Modal(document.getElementById('batchModal'));
        modal.show();
    }
    
    async startBatchJob() {
        try {
            const response = await fetch(`${this.baseUrl}/batch/jobs/start`, {
                method: 'POST'
            });
            
            const result = await response.json();
            
            if (response.ok) {
                document.getElementById('batchJobStatus').innerHTML = `
                    <div class="alert alert-success">
                        <h6>Batch Job Started</h6>
                        <p><strong>Job ID:</strong> ${result.jobId}</p>
                        <p><strong>Status:</strong> ${result.status}</p>
                        <p><strong>Start Time:</strong> ${new Date(result.startTime).toLocaleString()}</p>
                    </div>
                `;
                this.showToast('Batch job started successfully!', 'success');
            } else {
                throw new Error(result.error || 'Failed to start batch job');
            }
            
        } catch (error) {
            console.error('Error starting batch job:', error);
            this.showToast('Error starting batch job: ' + error.message, 'error');
        }
    }
    
    showLoading(show) {
        const spinner = document.getElementById('loadingSpinner');
        const container = document.getElementById('itemsTableContainer');
        const noResults = document.getElementById('noResults');
        
        if (show) {
            spinner.style.display = 'block';
            container.style.display = 'none';
            noResults.style.display = 'none';
        } else {
            spinner.style.display = 'none';
        }
    }
    
    showNoResults() {
        document.getElementById('loadingSpinner').style.display = 'none';
        document.getElementById('itemsTableContainer').style.display = 'none';
        document.getElementById('noResults').style.display = 'block';
        document.getElementById('paginationContainer').style.display = 'none';
    }
    
    showToast(message, type = 'info') {
        const toast = document.getElementById('toast');
        const toastMessage = document.getElementById('toastMessage');
        
        toastMessage.textContent = message;
        
        // Set toast color based on type
        toast.className = `toast ${type === 'error' ? 'bg-danger text-white' : type === 'success' ? 'bg-success text-white' : ''}`;
        
        const bsToast = new bootstrap.Toast(toast);
        bsToast.show();
    }
    
    formatDate(dateString) {
        if (!dateString) return 'N/A';
        return new Date(dateString).toLocaleDateString('en-US', {
            year: 'numeric',
            month: 'short',
            day: 'numeric',
            hour: '2-digit',
            minute: '2-digit'
        });
    }
    
    escapeHtml(text) {
        if (!text) return '';
        const div = document.createElement('div');
        div.textContent = text;
        return div.innerHTML;
    }
}

// Initialize the application when DOM is loaded
document.addEventListener('DOMContentLoaded', () => {
    window.app = new ListViewApp();
    
    // Add event listener for add item button
    document.querySelector('[data-bs-target="#addItemModal"]').addEventListener('click', () => {
        app.showAddItemModal();
    });
});