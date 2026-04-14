/**
 * Smart Resume Screener — Client-Side Application
 * 
 * Connects to the Java backend API at localhost:8080
 * Manages dynamic resume inputs, API calls, and result rendering.
 */

(() => {
    'use strict';

    // ═══════════════════════════════════════════════════
    //  Configuration
    // ═══════════════════════════════════════════════════

    const API_BASE = 'http://localhost:8080';
    const ENDPOINTS = {
        health: `${API_BASE}/api/health`,
        screen: `${API_BASE}/api/screen`,
    };

    // ═══════════════════════════════════════════════════
    //  DOM References
    // ═══════════════════════════════════════════════════

    const $ = (sel) => document.querySelector(sel);
    const $$ = (sel) => document.querySelectorAll(sel);

    const dom = {
        jobDescription: $('#jobDescription'),
        topK: $('#topK'),
        resumeEntries: $('#resumeEntries'),
        resumeCount: $('#resumeCount'),
        addResumeBtn: $('#addResumeBtn'),
        screenBtn: $('#screenBtn'),
        clearBtn: $('#clearBtn'),
        sampleBtn: $('#sampleBtn'),
        resultsSection: $('#resultsSection'),
        resultsContainer: $('#resultsContainer'),
        resultCountBadge: $('#resultCountBadge'),
        statsBar: $('#statsBar'),
        statProcessed: $('#statProcessed'),
        statReturned: $('#statReturned'),
        statTopScore: $('#statTopScore'),
        statAlgorithms: $('#statAlgorithms'),
        traceLogsBody: $('#traceLogsBody'),
        copyLogsBtn: $('#copyLogsBtn'),
        loadingOverlay: $('#loadingOverlay'),
        emptyState: $('#emptyState'),
        healthStatus: $('#healthStatus'),
        healthText: $('#healthText'),
    };

    let resumeCounter = 0;

    // ═══════════════════════════════════════════════════
    //  Health Check
    // ═══════════════════════════════════════════════════

    async function checkHealth() {
        try {
            dom.healthStatus.className = 'health-status checking';
            dom.healthText.textContent = 'Checking engine...';

            const res = await fetch(ENDPOINTS.health, { signal: AbortSignal.timeout(3000) });
            const data = await res.json();

            if (data.status === 'online') {
                dom.healthStatus.className = 'health-status online';
                dom.healthText.textContent = 'Engine Online';
            } else {
                throw new Error('Unexpected status');
            }
        } catch (e) {
            dom.healthStatus.className = 'health-status offline';
            dom.healthText.textContent = 'Engine Offline — Start the Java server';
        }
    }

    // ═══════════════════════════════════════════════════
    //  Resume Entry Management
    // ═══════════════════════════════════════════════════

    function addResumeEntry(name = '', text = '') {
        resumeCounter++;
        const index = resumeCounter;

        const entry = document.createElement('div');
        entry.className = 'resume-entry';
        entry.dataset.index = index;
        entry.innerHTML = `
            <div class="resume-entry-header">
                <span class="entry-number">${index}</span>
                <input type="text" id="resumeName_${index}" placeholder="Candidate Name" value="${escapeHtml(name)}">
                <button class="btn btn-danger btn-sm remove-resume-btn" data-index="${index}" type="button">✕</button>
            </div>
            <textarea id="resumeText_${index}" rows="5" placeholder="Paste resume content here...">${escapeHtml(text)}</textarea>
        `;

        dom.resumeEntries.appendChild(entry);
        updateResumeCount();

        // Animate in
        requestAnimationFrame(() => {
            entry.style.opacity = '1';
            entry.style.transform = 'translateY(0)';
        });
    }

    function removeResumeEntry(index) {
        const entry = dom.resumeEntries.querySelector(`[data-index="${index}"]`);
        if (entry) {
            entry.style.opacity = '0';
            entry.style.transform = 'translateY(-10px)';
            entry.style.transition = 'opacity 0.3s, transform 0.3s';
            setTimeout(() => {
                entry.remove();
                updateResumeCount();
            }, 300);
        }
    }

    function updateResumeCount() {
        const count = dom.resumeEntries.querySelectorAll('.resume-entry').length;
        dom.resumeCount.textContent = `${count} Resume${count !== 1 ? 's' : ''}`;
    }

    function getResumes() {
        const entries = dom.resumeEntries.querySelectorAll('.resume-entry');
        const resumes = [];

        entries.forEach(entry => {
            const idx = entry.dataset.index;
            const name = $(`#resumeName_${idx}`)?.value?.trim();
            const text = $(`#resumeText_${idx}`)?.value?.trim();

            if (name && text) {
                resumes.push({ name, text });
            }
        });

        return resumes;
    }

    // ═══════════════════════════════════════════════════
    //  Screening API Call
    // ═══════════════════════════════════════════════════

    async function screenCandidates() {
        const jobDescription = dom.jobDescription.value.trim();
        const topK = parseInt(dom.topK.value) || 5;
        const resumes = getResumes();

        // Validation
        if (!jobDescription) {
            shakeElement(dom.jobDescription);
            return alert('Please enter a job description.');
        }

        if (resumes.length === 0) {
            shakeElement(dom.resumeEntries);
            return alert('Please add at least one resume with a name and content.');
        }

        // Show loading
        dom.loadingOverlay.classList.remove('hidden');
        dom.screenBtn.disabled = true;

        try {
            const response = await fetch(ENDPOINTS.screen, {
                method: 'POST',
                headers: { 'Content-Type': 'application/json' },
                body: JSON.stringify({ jobDescription, topK, resumes }),
            });

            if (!response.ok) {
                const err = await response.json().catch(() => ({}));
                throw new Error(err.error || `Server error (${response.status})`);
            }

            const data = await response.json();

            if (data.success) {
                renderResults(data);
            } else {
                throw new Error(data.error || 'Unknown error');
            }
        } catch (e) {
            console.error('Screening failed:', e);
            alert('Screening failed: ' + e.message + '\n\nMake sure the Java server is running on port 8080.');
        } finally {
            dom.loadingOverlay.classList.add('hidden');
            dom.screenBtn.disabled = false;
        }
    }

    // ═══════════════════════════════════════════════════
    //  Result Rendering
    // ═══════════════════════════════════════════════════

    function renderResults(data) {
        const { results, traceLogs, candidatesProcessed, resultsReturned } = data;

        // Show results section, hide empty state
        dom.resultsSection.classList.remove('hidden');
        dom.emptyState.classList.add('hidden');

        // Update stats
        const topScore = results.length > 0 ? results[0].overallScore : 0;
        animateCounter(dom.statProcessed, candidatesProcessed);
        animateCounter(dom.statReturned, resultsReturned);
        dom.statTopScore.textContent = topScore.toFixed(4);
        dom.statAlgorithms.textContent = '4';

        // Update badge
        dom.resultCountBadge.textContent = resultsReturned;

        // Find max score for bar scaling
        const maxScore = results.length > 0 ? Math.max(...results.map(r => r.overallScore)) : 1;

        // Render result cards
        dom.resultsContainer.innerHTML = '';
        results.forEach((result, i) => {
            const card = createResultCard(result, maxScore, i);
            dom.resultsContainer.appendChild(card);
        });

        // Render trace logs
        renderTraceLogs(traceLogs);

        // Scroll to results
        dom.resultsSection.scrollIntoView({ behavior: 'smooth', block: 'start' });
    }

    function createResultCard(result, maxScore, animIndex) {
        const { rank, candidateName, overallScore, kmpMatches, tfidfScores } = result;
        const scorePercent = maxScore > 0 ? (overallScore / maxScore) * 100 : 0;

        const card = document.createElement('div');
        card.className = `result-card ${rank <= 3 ? 'rank-' + rank : ''}`;
        card.style.animationDelay = `${animIndex * 0.1}s`;

        // KMP tags HTML
        let kmpHtml = '';
        if (kmpMatches) {
            for (const [keyword, count] of Object.entries(kmpMatches)) {
                const hasMatch = count > 0;
                kmpHtml += `
                    <span class="kmp-tag ${hasMatch ? 'has-match' : 'no-match'}">
                        ${escapeHtml(keyword)}
                        <span class="kmp-count">${count}</span>
                    </span>
                `;
            }
        }

        // TF-IDF table rows
        let tfidfRows = '';
        if (tfidfScores) {
            for (const [keyword, score] of Object.entries(tfidfScores)) {
                tfidfRows += `
                    <tr>
                        <td>${escapeHtml(keyword)}</td>
                        <td>${Number(score).toFixed(6)}</td>
                    </tr>
                `;
            }
        }

        const tfidfId = `tfidf_${rank}`;

        card.innerHTML = `
            <div class="result-rank">#${rank}</div>
            <div class="result-name">${escapeHtml(candidateName)}</div>
            <div class="result-score">
                Overall Score: <strong>${overallScore.toFixed(6)}</strong>
            </div>
            <div class="score-bar-container">
                <div class="score-bar" style="width: 0%;" data-target="${scorePercent}"></div>
            </div>
            <div class="kmp-matches">${kmpHtml}</div>
            <button class="tfidf-toggle" data-target="${tfidfId}" type="button">
                ▶ Show TF-IDF Breakdown
            </button>
            <div class="tfidf-details" id="${tfidfId}">
                <table class="tfidf-table">
                    <thead>
                        <tr>
                            <th>Keyword</th>
                            <th>TF-IDF Score</th>
                        </tr>
                    </thead>
                    <tbody>${tfidfRows}</tbody>
                </table>
            </div>
        `;

        // Animate score bar after mount
        requestAnimationFrame(() => {
            setTimeout(() => {
                const bar = card.querySelector('.score-bar');
                if (bar) bar.style.width = bar.dataset.target + '%';
            }, 100 + animIndex * 150);
        });

        return card;
    }

    function renderTraceLogs(logs) {
        if (!logs || logs.length === 0) {
            dom.traceLogsBody.innerHTML = `
                <div class="empty-state">
                    <div class="empty-icon">📟</div>
                    <p>No trace logs generated</p>
                </div>
            `;
            return;
        }

        let html = '';
        for (const line of logs) {
            let className = 'trace-line';

            if (line.includes('━━━') || line.includes('═══')) {
                className += ' divider';
            } else if (line.includes('STEP') || line.includes('FINAL')) {
                className += ' step-header';
            } else if (line.includes('✓') || line.includes('Match found')) {
                className += ' match-found';
            } else if (line.includes('✗') || line.includes('NOT FOUND') || line.includes('No matches')) {
                className += ' no-match';
            } else if (line.includes('[ENGINE]')) {
                className += ' engine-log';
            } else if (line.includes('★') || line.includes('Total TF-IDF')) {
                className += ' score-line';
            }

            html += `<div class="${className}">${escapeHtml(line)}</div>`;
        }

        dom.traceLogsBody.innerHTML = html;
    }

    // ═══════════════════════════════════════════════════
    //  Sample Data
    // ═══════════════════════════════════════════════════

    function loadSampleData() {
        dom.jobDescription.value = `We are seeking an experienced Full-Stack Software Engineer to join our engineering team. 

The ideal candidate should have strong proficiency in Java, Python, and JavaScript. Experience with React, Node.js, and REST API development is essential. Knowledge of SQL and NoSQL databases (PostgreSQL, MongoDB) is required. 

The role involves designing scalable microservices on AWS cloud infrastructure. Familiarity with Docker, Kubernetes, and CI/CD pipelines (Jenkins, GitHub Actions) is highly desirable. 

Strong understanding of data structures, algorithms, and system design is a must. The candidate should demonstrate experience with agile development, test-driven development (TDD), and version control using Git.`;

        // Clear existing entries
        dom.resumeEntries.innerHTML = '';
        resumeCounter = 0;

        const samples = [
            {
                name: 'Aarav Sharma',
                text: `Full-Stack Developer with 4 years of experience building enterprise applications. Proficient in Java, Spring Boot, and Python Django framework. Extensive experience with React and JavaScript for frontend development. Built REST APIs serving 10,000+ requests per minute. Expert in PostgreSQL and MongoDB database design and optimization. Deployed microservices on AWS using Docker and Kubernetes clusters. Implemented CI/CD pipelines with Jenkins and GitHub Actions. Strong foundation in data structures and algorithms from competitive programming background. Practiced agile development with Scrum methodology. Test-driven development advocate with 90%+ code coverage. Git and GitHub power user.`
            },
            {
                name: 'Priya Patel',
                text: `Software Engineer specializing in backend systems and cloud architecture. 3 years of experience with Java and Spring ecosystem. Familiar with Python scripting for automation tasks. Basic knowledge of JavaScript and HTML for web interfaces. Designed and built REST APIs for e-commerce platform. Experience with MySQL and basic understanding of NoSQL concepts. Worked with AWS EC2 and S3 services. Learning Docker containerization. Good understanding of algorithms and problem-solving. Follows agile methodologies in daily work. Uses Git for version control.`
            },
            {
                name: 'Rohan Verma',
                text: `Machine Learning Engineer with 5 years of experience. Expert in Python, TensorFlow, and PyTorch deep learning frameworks. Built recommendation systems processing millions of data points. Strong background in data structures and algorithms. Experience with SQL databases and data pipelines. Published research papers on natural language processing. Familiar with cloud computing on Google Cloud Platform. Used Docker for model deployment. Knowledge of REST APIs for model serving. Basic familiarity with Java and JavaScript. Agile team player with experience in cross-functional collaboration. Git user for code management.`
            },
            {
                name: 'Ananya Gupta',
                text: `Frontend Developer with 2 years of experience focused on UI/UX. Expert in React, JavaScript, TypeScript, and modern CSS frameworks. Built responsive web applications with excellent user experience. Familiar with Node.js for backend development. Basic knowledge of Python and databases. Created REST API integrations for single-page applications. Experience with Git version control and GitHub workflows. Understanding of agile development processes. Interested in learning cloud technologies and containerization. Completed coursework in data structures and algorithms.`
            },
            {
                name: 'Vikram Singh',
                text: `DevOps and Cloud Engineer with 6 years of experience. Expert in AWS cloud infrastructure, Docker, and Kubernetes orchestration. Built and maintained CI/CD pipelines using Jenkins and GitHub Actions. Proficient in Python and Bash scripting for infrastructure automation. Experience with Java microservices deployment and monitoring. Designed scalable system architectures handling millions of users. Strong knowledge of PostgreSQL, Redis, and MongoDB databases. Implemented REST API gateways and load balancers. Deep understanding of algorithms for optimization problems. Agile and DevOps culture champion. Advanced Git workflow management with branching strategies.`
            },
        ];

        samples.forEach(s => addResumeEntry(s.name, s.text));
        dom.topK.value = 5;
    }

    // ═══════════════════════════════════════════════════
    //  Utility Functions
    // ═══════════════════════════════════════════════════

    function escapeHtml(str) {
        if (!str) return '';
        const div = document.createElement('div');
        div.textContent = str;
        return div.innerHTML;
    }

    function shakeElement(el) {
        el.style.animation = 'none';
        el.offsetHeight; // force reflow
        el.style.animation = 'shake 0.4s ease';
        setTimeout(() => { el.style.animation = ''; }, 400);
    }

    function animateCounter(el, target) {
        const duration = 800;
        const start = parseInt(el.textContent) || 0;
        const diff = target - start;
        const startTime = performance.now();

        function step(currentTime) {
            const elapsed = currentTime - startTime;
            const progress = Math.min(elapsed / duration, 1);
            const eased = 1 - Math.pow(1 - progress, 3); // ease-out cubic
            el.textContent = Math.round(start + diff * eased);
            if (progress < 1) requestAnimationFrame(step);
        }

        requestAnimationFrame(step);
    }

    function clearAll() {
        dom.jobDescription.value = '';
        dom.topK.value = 5;
        dom.resumeEntries.innerHTML = '';
        resumeCounter = 0;
        updateResumeCount();
        dom.resultsSection.classList.add('hidden');
        dom.emptyState.classList.remove('hidden');
        dom.resultsContainer.innerHTML = '';
        dom.traceLogsBody.innerHTML = `
            <div class="empty-state">
                <div class="empty-icon">📟</div>
                <p>No trace logs yet</p>
                <p class="empty-hint">Run a screening to see algorithm execution details</p>
            </div>
        `;
    }

    function copyTraceLogs() {
        const text = dom.traceLogsBody.innerText;
        navigator.clipboard.writeText(text).then(() => {
            const btn = dom.copyLogsBtn;
            const original = btn.textContent;
            btn.textContent = '✓ Copied!';
            setTimeout(() => { btn.textContent = original; }, 2000);
        }).catch(() => {
            alert('Failed to copy. Please select and copy manually.');
        });
    }

    // ═══════════════════════════════════════════════════
    //  Event Listeners
    // ═══════════════════════════════════════════════════

    function init() {
        // Health check
        checkHealth();
        setInterval(checkHealth, 15000); // Re-check every 15s

        // Add resume button
        dom.addResumeBtn.addEventListener('click', () => addResumeEntry());

        // Remove resume (delegated)
        dom.resumeEntries.addEventListener('click', (e) => {
            const btn = e.target.closest('.remove-resume-btn');
            if (btn) {
                removeResumeEntry(btn.dataset.index);
            }
        });

        // Screen button
        dom.screenBtn.addEventListener('click', screenCandidates);

        // Clear button
        dom.clearBtn.addEventListener('click', clearAll);

        // Sample data button
        dom.sampleBtn.addEventListener('click', loadSampleData);

        // Copy logs button
        dom.copyLogsBtn.addEventListener('click', copyTraceLogs);

        // TF-IDF toggle (delegated)
        document.addEventListener('click', (e) => {
            const toggle = e.target.closest('.tfidf-toggle');
            if (toggle) {
                const targetId = toggle.dataset.target;
                const details = document.getElementById(targetId);
                if (details) {
                    const isOpen = details.classList.contains('open');
                    details.classList.toggle('open');
                    toggle.textContent = isOpen
                        ? '▶ Show TF-IDF Breakdown'
                        : '▼ Hide TF-IDF Breakdown';
                }
            }
        });

        // Keyboard shortcut: Ctrl+Enter to screen
        document.addEventListener('keydown', (e) => {
            if ((e.ctrlKey || e.metaKey) && e.key === 'Enter') {
                e.preventDefault();
                screenCandidates();
            }
        });

        // Add an initial empty resume entry
        addResumeEntry();
    }

    // Start the app
    document.addEventListener('DOMContentLoaded', init);

})();
