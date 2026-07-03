/**
 * Local Notes — Frontend App
 * 双栏布局：左侧笔记列表 + 右侧 Markdown 渲染
 */

// ============================================
// State
// ============================================

const state = {
    notes: [],
    tags: [],
    activeNoteId: null,
    searchQuery: '',
    activeTag: null,
};

// ============================================
// DOM Refs
// ============================================

const $noteList = document.getElementById('noteList');
const $tagsList = document.getElementById('tagsList');
const $searchInput = document.getElementById('searchInput');
const $emptyState = document.getElementById('emptyState');
const $welcome = document.getElementById('welcome');
const $noteDetail = document.getElementById('noteDetail');
const $noteTitle = document.getElementById('noteTitle');
const $noteDate = document.getElementById('noteDate');
const $noteWordCount = document.getElementById('noteWordCount');
const $noteTags = document.getElementById('noteTags');
const $noteBody = document.getElementById('noteBody');

// ============================================
// API Helpers
// ============================================

async function fetchJSON(path) {
    const res = await fetch(path);
    if (!res.ok) throw new Error(`HTTP ${res.status}: ${res.statusText}`);
    return res.json();
}

// ============================================
// Data Loading
// ============================================

async function loadNotes() {
    try {
        let url = '/api/notes?sort=modified&order=desc';
        if (state.activeTag) {
            url += '&tag=' + encodeURIComponent(state.activeTag);
        }
        state.notes = await fetchJSON(url);
        state.tags = await fetchJSON('/api/tags');
        renderSidebar();
        renderTags();
    } catch (err) {
        console.error('Failed to load notes:', err);
        showError('无法连接笔记服务，请确认服务已启动');
    }
}

async function loadNote(id) {
    try {
        const note = await fetchJSON('/api/notes/' + encodeURIComponent(id));
        renderNoteDetail(note);
        state.activeNoteId = id;
        highlightActiveItem();
    } catch (err) {
        console.error('Failed to load note:', err);
        showError('无法加载笔记内容');
    }
}

// ============================================
// Rendering: Sidebar
// ============================================

function renderSidebar() {
    $noteList.innerHTML = '';

    const filtered = state.notes.filter(note => {
        if (!state.searchQuery) return true;
        const q = state.searchQuery.toLowerCase();
        return (
            note.title.toLowerCase().includes(q) ||
            note.tags.some(t => t.toLowerCase().includes(q)) ||
            note.excerpt.toLowerCase().includes(q)
        );
    });

    if (filtered.length === 0) {
        $noteList.innerHTML = `
            <div class="empty-state">
                <p>${state.notes.length === 0 ? '还没有笔记' : '没有匹配的笔记'}</p>
                <p class="hint">${state.notes.length === 0 ? '让 AI 帮你总结一段对话吧 💡' : '试试换个关键词'}</p>
            </div>
        `;
        return;
    }

    filtered.forEach(note => {
        const item = document.createElement('div');
        item.className = 'note-item' + (note.id === state.activeNoteId ? ' active' : '');
        item.dataset.id = note.id;

        const dateLabel = formatDate(note.modified);
        const tagsHTML = note.tags.slice(0, 3).map(t =>
            `<span class="note-item-tag">${escapeHTML(t)}</span>`
        ).join('');

        item.innerHTML = `
            <div class="note-item-title">${escapeHTML(note.title)}</div>
            <div class="note-item-meta">
                <span>${dateLabel}</span>
                <span>${note.wordCount} 字</span>
            </div>
            ${tagsHTML ? `<div class="note-item-tags">${tagsHTML}</div>` : ''}
        `;

        item.addEventListener('click', () => {
            state.activeNoteId = note.id;
            loadNote(note.id);
            highlightActiveItem();
        });

        $noteList.appendChild(item);
    });
}

function highlightActiveItem() {
    document.querySelectorAll('.note-item').forEach(el => {
        el.classList.toggle('active', el.dataset.id === state.activeNoteId);
    });
}

// ============================================
// Rendering: Tags
// ============================================

function renderTags() {
    $tagsList.innerHTML = '';

    if (state.tags.length === 0) return;

    state.tags.forEach(tag => {
        const el = document.createElement('span');
        el.className = 'tag-item' + (tag.name === state.activeTag ? ' active' : '');
        el.textContent = `${tag.name} (${tag.count})`;
        el.addEventListener('click', () => {
            if (state.activeTag === tag.name) {
                state.activeTag = null;
            } else {
                state.activeTag = tag.name;
            }
            loadNotes();
        });
        $tagsList.appendChild(el);
    });
}

// ============================================
// Rendering: Note Detail
// ============================================

function renderNoteDetail(note) {
    // Hide welcome, show detail
    $welcome.style.display = 'none';
    $noteDetail.style.display = 'block';

    // Header
    $noteTitle.textContent = note.title;
    $noteDate.textContent = '📅 ' + formatFullDate(note.modified);
    $noteWordCount.textContent = note.wordCount + ' 字';

    // Tags
    $noteTags.innerHTML = note.tags.map(t =>
        `<span class="note-tag-pill">${escapeHTML(t)}</span>`
    ).join('');

    // Body — render Markdown
    try {
        marked.setOptions({
            breaks: true,
            gfm: true,
        });
        const html = marked.parse(note.content);
        $noteBody.innerHTML = html;

        // Syntax highlighting
        $noteBody.querySelectorAll('pre code').forEach(block => {
            hljs.highlightElement(block);
        });
    } catch (err) {
        console.error('Failed to render markdown:', err);
        $noteBody.innerHTML = '<p style="color:red;">Markdown 渲染失败</p>';
    }
}

// ============================================
// Events
// ============================================

$searchInput.addEventListener('input', () => {
    state.searchQuery = $searchInput.value.trim();
    renderSidebar();
});

// Keyboard shortcut: / to focus search
document.addEventListener('keydown', (e) => {
    if (e.key === '/' && document.activeElement !== $searchInput) {
        e.preventDefault();
        $searchInput.focus();
    }
});

// ============================================
// Utilities
// ============================================

function formatDate(dateStr) {
    try {
        const d = new Date(dateStr);
        const now = new Date();
        const diffMs = now - d;
        const diffDays = Math.floor(diffMs / (1000 * 60 * 60 * 24));

        if (diffDays === 0) return '今天';
        if (diffDays === 1) return '昨天';
        if (diffDays < 7) return `${diffDays} 天前`;

        const month = String(d.getMonth() + 1).padStart(2, '0');
        const day = String(d.getDate()).padStart(2, '0');
        return `${d.getFullYear()}-${month}-${day}`;
    } catch {
        return dateStr?.slice(0, 10) || '';
    }
}

function formatFullDate(dateStr) {
    try {
        const d = new Date(dateStr);
        const month = String(d.getMonth() + 1).padStart(2, '0');
        const day = String(d.getDate()).padStart(2, '0');
        const hours = String(d.getHours()).padStart(2, '0');
        const minutes = String(d.getMinutes()).padStart(2, '0');
        return `${d.getFullYear()}-${month}-${day} ${hours}:${minutes}`;
    } catch {
        return dateStr?.slice(0, 16) || '';
    }
}

function escapeHTML(str) {
    const div = document.createElement('div');
    div.textContent = str;
    return div.innerHTML;
}

function showError(msg) {
    console.error(msg);
}

// ============================================
// Init
// ============================================

function init() {
    loadNotes();

    // Poll for updates every 10 seconds
    setInterval(loadNotes, 10000);

    // Check URL hash for direct note linking
    const hash = window.location.hash.slice(1);
    if (hash) {
        state.activeNoteId = hash;
        loadNote(hash);
    }
}

document.addEventListener('DOMContentLoaded', init);
