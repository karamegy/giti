// تهيئة Firebase
const firebaseConfig = {
    apiKey: "AIzaSyAekw5iD-7t-BeRbrVBykXNWqtY0C7y7ug",
    authDomain: "tarazan-284f3.firebaseapp.com",
    projectId: "tarazan-284f3",
    storageBucket: "tarazan-284f3.firebasestorage.app",
    messagingSenderId: "382519802983",
    appId: "1:382519802983:web:c5826a8cdba73335a528c2",
    measurementId: "G-KCRSY63RTC"
};

if (!firebase.apps.length) {
    firebase.initializeApp(firebaseConfig);
}
const db = firebase.firestore();
const auth = firebase.auth();

// 1. التحقق من نتيجة إعادة التوجيه عند فتح التطبيق
auth.getRedirectResult().then(async (result) => {
    if (result && result.user) {
        await processGoogleUser(result.user);
    }
}).catch((error) => {
    console.error("خطأ في استكمال تسجيل الدخول عبر Google:", error);
});

// محرك المؤثرات الصوتية الفضائية المدمج (Web Audio API)
const SpaceAudioEngine = {
    ctx: null,
    enabled: true,
    init() {
        if (!this.ctx && (window.AudioContext || window.webkitAudioContext)) {
            this.ctx = new (window.AudioContext || window.webkitAudioContext)();
        }
        if (this.ctx && this.ctx.state === 'suspended') {
            this.ctx.resume().catch(() => {});
        }
    },
    playTone(freqStart, freqEnd, duration, type = 'sawtooth', vol = 0.08) {
        if (!this.enabled) return;
        this.init();
        if (!this.ctx) return;
        try {
            const osc = this.ctx.createOscillator();
            const gain = this.ctx.createGain();
            osc.type = type;
            osc.frequency.setValueAtTime(freqStart, this.ctx.currentTime);
            osc.frequency.exponentialRampToValueAtTime(Math.max(20, freqEnd), this.ctx.currentTime + duration);
            gain.gain.setValueAtTime(vol, this.ctx.currentTime);
            gain.gain.exponentialRampToValueAtTime(0.001, this.ctx.currentTime + duration);
            osc.connect(gain);
            gain.connect(this.ctx.destination);
            osc.start();
            osc.stop(this.ctx.currentTime + duration);
        } catch (e) {}
    },
    laser() { this.playTone(880, 220, 0.09, 'sawtooth', 0.06); },
    missile() { this.playTone(620, 180, 0.14, 'triangle', 0.07); },
    emp() {
        this.playTone(1100, 90, 0.45, 'sine', 0.14);
        this.playTone(440, 55, 0.45, 'sawtooth', 0.08);
    },
    beam() {
        this.playTone(320, 640, 0.35, 'sawtooth', 0.1);
    },
    enemyLaser() { this.playTone(420, 140, 0.11, 'square', 0.04); },
    hit() { this.playTone(260, 110, 0.07, 'triangle', 0.08); },
    explosion() { this.playTone(150, 32, 0.25, 'sawtooth', 0.12); },
    powerup() {
        this.playTone(520, 780, 0.1, 'sine', 0.08);
        setTimeout(() => this.playTone(780, 1040, 0.14, 'sine', 0.08), 80);
    },
    bossAlert() {
        this.playTone(220, 180, 0.22, 'sawtooth', 0.1);
        setTimeout(() => this.playTone(260, 200, 0.25, 'sawtooth', 0.1), 240);
    }
};

function vibrateDevice(ms) {
    if (navigator.vibrate) {
        try { navigator.vibrate(ms); } catch (e) {}
    }
}

function toggleGameSound() {
    SpaceAudioEngine.enabled = !SpaceAudioEngine.enabled;
    const btn = document.getElementById('sound-btn');
    if (btn) btn.innerText = SpaceAudioEngine.enabled ? '🔊' : '🔇';
}

// تصاميم المراكب الحربية الفرعونية ومراكب المرتزقة والزعماء (SVG خفيفة ومضيئة)
const WARSHIP_SVGS = {
    pharaoh_horus: `
        <svg width="54" height="50" viewBox="0 0 64 60" style="filter:drop-shadow(0 0 8px #ffd32a);">
            <path d="M32 58 L24 38 L4 24 L18 16 L28 24 L32 8 L36 24 L46 16 L60 24 L40 38 Z" fill="#f1c40f" stroke="#fff3a1" stroke-width="1.5"/>
            <path d="M32 50 L27 34 L32 18 L37 34 Z" fill="#1e272e"/>
            <circle cx="32" cy="34" r="5" fill="#00f3ff"/>
            <path d="M12 23 L24 30 M52 23 L40 30" stroke="#00f3ff" stroke-width="2"/>
        </svg>`,
    pharaoh_anubis: `
        <svg width="64" height="58" viewBox="0 0 74 68" style="filter:drop-shadow(0 0 10px #00f3ff);">
            <polygon points="37,65 14,42 10,12 24,24 37,6 50,24 64,12 60,42" fill="#192a56" stroke="#f1c40f" stroke-width="2.2"/>
            <polygon points="37,56 24,38 37,18 50,38" fill="#f1c40f"/>
            <circle cx="37" cy="38" r="6" fill="#00f3ff"/>
            <rect x="17" y="40" width="4" height="12" fill="#ffd32a"/>
            <rect x="53" y="40" width="4" height="12" fill="#ffd32a"/>
        </svg>`,
    merc_viper: `
        <svg width="52" height="50" viewBox="0 0 60 58" style="filter:drop-shadow(0 0 8px #ff3838);">
            <polygon points="30,56 18,36 4,42 14,14 26,22 30,6 34,22 46,14 56,42 42,36" fill="#2f3542" stroke="#ff3838" stroke-width="1.8"/>
            <polygon points="30,48 24,28 30,14 36,28" fill="#ff3838"/>
            <circle cx="30" cy="30" r="4" fill="#ff9f43"/>
        </svg>`,
    merc_dreadnought: `
        <svg width="66" height="56" viewBox="0 0 76 64" style="filter:drop-shadow(0 0 10px #ff9f43);">
            <path d="M38 60 L12 46 L6 20 L22 10 L54 10 L70 20 L64 46 Z" fill="#3d3d3d" stroke="#ff9f43" stroke-width="2"/>
            <rect x="16" y="34" width="6" height="18" fill="#ff3838"/>
            <rect x="54" y="34" width="6" height="18" fill="#ff3838"/>
            <polygon points="38,52 26,28 38,16 50,28" fill="#ff4757"/>
            <circle cx="38" cy="32" r="6" fill="#feca57"/>
        </svg>`,
    boss_pharaoh: `
        <svg width="150" height="115" viewBox="0 0 160 120" style="filter:drop-shadow(0 0 18px #ffd32a);">
            <path d="M80 116 L54 84 L8 60 L24 30 L56 44 L80 10 L104 44 L136 30 L152 60 L106 84 Z" fill="#1e272e" stroke="#ffd32a" stroke-width="3"/>
            <path d="M80 104 L62 74 L30 56 L58 50 L80 22 L102 50 L130 56 L98 74 Z" fill="#f1c40f" opacity="0.9"/>
            <circle cx="80" cy="64" r="14" fill="#0b0c2a" stroke="#00f3ff" stroke-width="3"/>
            <circle cx="80" cy="64" r="7" fill="#00f3ff"/>
            <rect x="34" y="66" width="6" height="22" fill="#00f3ff"/>
            <rect x="120" y="66" width="6" height="22" fill="#00f3ff"/>
        </svg>`,
    boss_mercenary: `
        <svg width="155" height="115" viewBox="0 0 164 120" style="filter:drop-shadow(0 0 18px #ff007f);">
            <polygon points="82,116 48,90 10,74 16,32 48,20 82,8 116,20 148,32 154,74 116,90" fill="#1b1464" stroke="#ff3838" stroke-width="3"/>
            <polygon points="82,102 56,76 32,62 56,34 82,20 108,34 132,62 108,76" fill="#2f3640" stroke="#ff9f43" stroke-width="2"/>
            <circle cx="82" cy="62" r="15" fill="#ff007f" stroke="#ffffff" stroke-width="2"/>
            <rect x="26" y="68" width="8" height="24" fill="#ff3838"/>
            <rect x="130" y="68" width="8" height="24" fill="#ff3838"/>
            <rect x="54" y="84" width="6" height="20" fill="#ff9f43"/>
            <rect x="104" y="84" width="6" height="20" fill="#ff9f43"/>
        </svg>`
};

// التقط عناصر الواجهة
const gameContainer = document.getElementById('game-container');
const deepSpaceBg = document.getElementById('deep-space-bg');
const loginScreen = document.getElementById('login-screen');
const mainMenu = document.getElementById('main-menu');
const bottomNavBar = document.getElementById('bottom-nav-bar');
const topProfileBadge = document.getElementById('top-profile-badge');
const shopModal = document.getElementById('shop-modal');
const gameScreen = document.getElementById('game-screen');
const splitScreenContainer = document.getElementById('split-screen-container');
const lordStoreScreen = document.getElementById('lord-store-screen');
const ui = document.getElementById('ui');
const bossHud = document.getElementById('boss-hud');
const bossNameLabel = document.getElementById('boss-name-label');
const bossHpText = document.getElementById('boss-hp-text');
const bossHpFill = document.getElementById('boss-hp-fill');
const waveBanner = document.getElementById('wave-banner');
const levelDisplay = document.getElementById('level-display');
const controls = document.getElementById('controls');
const player = document.getElementById('player');
const floatingStoreBtn = document.getElementById('floating-store-btn');
const hyperBeamEl = document.getElementById('hyper-beam');
const empBtn = document.getElementById('emp-btn');
const empChargeText = document.getElementById('emp-charge-text');
const beamBtn = document.getElementById('beam-btn');
const beamChargeText = document.getElementById('beam-charge-text');

const usernameInput = document.getElementById('username-input');
const passwordInput = document.getElementById('password-input');
const welcomeTitle = document.getElementById('welcome-title');
const userStatusDesc = document.getElementById('user-status-desc');
const profileAvatarIcon = document.getElementById('profile-avatar-icon');
const profileDisplayName = document.getElementById('profile-display-name');
const profileDisplayRank = document.getElementById('profile-display-rank');
const screenTitle = document.getElementById('screen-title');
const screenDesc = document.getElementById('screen-desc');
const highScoreText = document.getElementById('high-score-text');
const startBtn = document.getElementById('start-btn');
const scoreDisplay = document.getElementById('score');
const livesDisplay = document.getElementById('lives');
const liveGemsDisplay = document.getElementById('live-gems');
const chatMessagesBox = document.getElementById('chat-messages-box');
const chatTextInput = document.getElementById('chat-text-input');
const navAdminBtn = document.getElementById('nav-admin-btn');
const adminUsersList = document.getElementById('admin-users-list');
const fireBtn = document.getElementById('fire-btn');

// بيانات اللاعب والحالة
let currentPlayer = localStorage.getItem('currentSpacePilotV10') || '';
let currentPilotData = {
    name: '',
    highScores: {1:0, 2:0, 3:0, 4:0, 5:0, 6:0, 7:0, 8:0, 9:0, 10:0},
    ship: '🛸',
    gems: 1500,
    stars: 3500,
    inventory: [],
    isBanned: false,
    isMuted: false,
    isAdmin: false
};

let isTouchingScreen = false;
let selectedShipIcon = '🛸';

// متغيرات المحرك عالي السرعة (Zero-Reflow)
let containerW = 480;
let containerH = 800;
let playerX = 240;
let playerY = 640;
let playerProjectiles = [];
let enemyProjectiles = [];
let activeEntities = [];
let currentBoss = null;
let weaponTier = 1;
let homingAmmo = 0;
let empCharge = 100;
let beamCharge = 100;
let hyperBeamTimer = 0;
let beamTickTimer = 0;
let nextBossScore = 250;
let lastFrameTime = 0;
let bannerTimeout = null;

function syncContainerBounds() {
    containerW = gameContainer.clientWidth || 480;
    containerH = gameContainer.clientHeight || window.innerHeight;
    playerY = containerH - 155;
}
window.addEventListener('resize', syncContainerBounds);

function showWaveBanner(text) {
    if (!waveBanner) return;
    waveBanner.innerText = text;
    waveBanner.classList.add('show');
    if (bannerTimeout) clearTimeout(bannerTimeout);
    bannerTimeout = setTimeout(() => {
        waveBanner.classList.remove('show');
    }, 2600);
}

function updateSpecialWeaponButtons() {
    if (empBtn && empChargeText) {
        const pct = Math.min(100, Math.floor(empCharge));
        empChargeText.innerText = pct + '%';
        if (pct >= 100) {
            empBtn.classList.remove('not-ready');
            empBtn.classList.add('ready-pulse');
        } else {
            empBtn.classList.add('not-ready');
            empBtn.classList.remove('ready-pulse');
        }
    }
    if (beamBtn && beamChargeText) {
        const pct = Math.min(100, Math.floor(beamCharge));
        beamChargeText.innerText = pct + '%';
        if (pct >= 100) {
            beamBtn.classList.remove('not-ready');
            beamBtn.classList.add('ready-pulse');
        } else {
            beamBtn.classList.add('not-ready');
            beamBtn.classList.remove('ready-pulse');
        }
    }
}

function addWeaponEnergy(empGain, beamGain) {
    empCharge = Math.min(100, empCharge + empGain);
    beamCharge = Math.min(100, beamCharge + beamGain);
    updateSpecialWeaponButtons();
}

// 1. تفعيل النبضة الكهرومغناطيسية (EMP Shockwave)
function activateEMP() {
    if (!isPlaying || isPaused || empCharge < 100) return;
    empCharge = 0;
    updateSpecialWeaponButtons();
    SpaceAudioEngine.emp();
    vibrateDevice(75);
    triggerShake();

    // رسم موجة الصدمة من مكان اللاعب
    const wave = document.createElement('div');
    wave.classList.add('emp-shockwave');
    wave.style.setProperty('--empx', (playerX - 60) + 'px');
    wave.style.setProperty('--empy', (playerY - 40) + 'px');
    gameContainer.appendChild(wave);
    setTimeout(() => wave.remove(), 560);

    // مسح جميع قذائف الأعداء فوراً
    enemyProjectiles.forEach(ep => ep.el.remove());
    enemyProjectiles = [];

    // شل حركة المراكب المعادية وتدمير الضعيفة منها
    for (let i = activeEntities.length - 1; i >= 0; i--) {
        const ent = activeEntities[i];
        if (ent.type === 'warship' || ent.type === 'meteor') {
            ent.stunTimer = 140; // شلل لمدة ~2.3 ثانية
            ent.hp -= 3;
            if (ent.hp <= 0) {
                createExplosionEffect(ent.x + ent.w / 2, ent.y + ent.h / 2);
                score += ent.scoreVal;
                ent.el.remove();
                activeEntities.splice(i, 1);
            } else if (ent.hpBarEl) {
                ent.hpBarEl.style.width = Math.max(0, (ent.hp / ent.maxHp) * 100) + '%';
            }
        }
    }
    scoreDisplay.innerText = score;

    // إلحاق ضرر كبير بالزعيم إن وجد
    if (currentBoss) {
        const empBossDmg = Math.max(12, Math.round(currentBoss.maxHp * 0.25));
        damageBoss(empBossDmg);
    }

    showWaveBanner("🌀 نبضة EMP: تم تدمير قذائف العدو وشل الأسطول!");
}

// 2. تفعيل الشعاع الكوني المستمر (Hyper-Beam)
function activateHyperBeam() {
    if (!isPlaying || isPaused || beamCharge < 100) return;
    beamCharge = 0;
    hyperBeamTimer = 150; // يستمر ~2.5 ثانية
    beamTickTimer = 0;
    updateSpecialWeaponButtons();
    SpaceAudioEngine.beam();
    vibrateDevice(60);

    if (hyperBeamEl) {
        hyperBeamEl.style.height = Math.max(100, playerY + 10) + 'px';
        hyperBeamEl.style.transform = `translate3d(${playerX - 17}px, 0, 0)`;
        hyperBeamEl.style.display = 'block';
    }
    showWaveBanner("☀️ إطلاق الشعاع الكوني الحارق!");
}

// التعامل مع لمس وتحريك المركبة
gameContainer.addEventListener('touchstart', (e) => {
    SpaceAudioEngine.init();
    if (!isPlaying || isPaused) return;
    if (e.target.closest('#controls') || e.target.closest('#ui') || e.target.closest('#floating-store-btn') || e.target.closest('#split-screen-container')) return;
    isTouchingScreen = true;
    updateTouchPosition(e.touches[0].clientX);
}, { passive: true });

gameContainer.addEventListener('touchmove', (e) => {
    if (!isPlaying || isPaused || !isTouchingScreen) return;
    if (e.target.closest('#split-screen-container')) return;
    updateTouchPosition(e.touches[0].clientX);
}, { passive: true });

gameContainer.addEventListener('touchend', () => { isTouchingScreen = false; });

gameContainer.addEventListener('mousedown', (e) => {
    SpaceAudioEngine.init();
    if (!isPlaying || isPaused) return;
    if (e.target.closest('#controls') || e.target.closest('#ui') || e.target.closest('#floating-store-btn') || e.target.closest('#split-screen-container')) return;
    isTouchingScreen = true;
    updateTouchPosition(e.clientX);
});

window.addEventListener('mousemove', (e) => {
    if (!isPlaying || isPaused || !isTouchingScreen) return;
    updateTouchPosition(e.clientX);
});

window.addEventListener('mouseup', () => { isTouchingScreen = false; });

function updateTouchPosition(clientX) {
    const rect = gameContainer.getBoundingClientRect();
    playerX = clientX - rect.left;
    if (playerX < 34) playerX = 34;
    if (playerX > containerW - 34) playerX = containerW - 34;
    player.style.transform = `translate3d(${playerX - 32}px, ${playerY}px, 0)`;
    if (hyperBeamTimer > 0 && hyperBeamEl) {
        hyperBeamEl.style.transform = `translate3d(${playerX - 17}px, 0, 0)`;
    }
}

// أحداث زر الإطلاق
fireBtn.addEventListener('mousedown', onFireButtonDown);
fireBtn.addEventListener('mouseup', onFireButtonUp);
fireBtn.addEventListener('mouseleave', onFireButtonUp);
fireBtn.addEventListener('touchstart', (e) => { e.preventDefault(); SpaceAudioEngine.init(); onFireButtonDown(); });
fireBtn.addEventListener('touchend', onFireButtonUp);

function onFireButtonDown() {
    if (!isPlaying || isPaused) return;
    if (isAutoFire) { disableAutoFire(); return; }
    firePressTimer = setTimeout(() => { enableAutoFire(); }, 350);
}

function onFireButtonUp() {
    if (!isPlaying || isPaused) return;
    if (firePressTimer) {
        clearTimeout(firePressTimer);
        firePressTimer = null;
        if (!isAutoFire) { fireWeapon(); }
    }
}

// التحقق من الجلسة السابقة
if (currentPlayer) {
    loadPlayerDataFromCloud(currentPlayer, (data) => {
        if (data) {
            if (data.isBanned) {
                alert('❌ حسابك محظور نهائياً من قبل الإدارة.');
                logoutPlayer();
                return;
            }
            currentPilotData = data;
        }
        checkKidsAccountAndApplyTheme(currentPlayer);
        updateUserInterfaceProfile();
        loginScreen.style.display = 'none';
        mainMenu.style.display = 'flex';
        bottomNavBar.style.display = 'flex';
        topProfileBadge.style.display = 'flex';
        floatingStoreBtn.style.display = 'flex';
        checkAdminPermissions();
        initChatListener();
    });
}

function switchSection(sectionId, btnElement) {
    document.querySelectorAll('.section-container').forEach(sec => sec.classList.remove('active-section'));
    document.querySelectorAll('.nav-item').forEach(nav => nav.classList.remove('active'));
    
    document.getElementById(sectionId).classList.add('active-section');
    btnElement.classList.add('active');
}

function checkAdminPermissions() {
    if (currentPlayer === 'admin' || currentPilotData.isAdmin) {
        navAdminBtn.style.display = 'flex';
    } else {
        navAdminBtn.style.display = 'none';
    }
}

// 2. دالة معالجة بيانات المستخدم بعد نجاح تسجيل الدخول من Google
async function processGoogleUser(user) {
    let name = user.displayName || user.email.split('@')[0];

    const docRef = db.collection("spacePilotsV10").doc(name);
    let doc = await docRef.get();

    if (doc.exists && doc.data().isBanned) {
        alert('❌ هذا الحساب محظور من دخول التطبيق.');
        return;
    }

    if (!doc.exists) {
        currentPilotData = {
            name: name,
            password: '',
            highScores: {1:0, 2:0, 3:0, 4:0, 5:0, 6:0, 7:0, 8:0, 9:0, 10:0},
            ship: '🛸',
            gems: 1500,
            stars: 3500,
            inventory: [],
            isBanned: false,
            isMuted: false,
            isAdmin: (name === 'admin'),
            lastLogin: firebase.firestore.FieldValue.serverTimestamp()
        };
        await docRef.set(currentPilotData);
    } else {
        currentPilotData = doc.data();
        currentPilotData.name = name;
        if (currentPilotData.gems === undefined) currentPilotData.gems = 1500;
        if (currentPilotData.stars === undefined) currentPilotData.stars = 3500;
    }

    currentPlayer = name;
    localStorage.setItem('currentSpacePilotV10', currentPlayer);

    alert(`🎉 أهلاً بك يا ${name}! تم تسجيل الدخول بنجاح عبر Google.`);
    checkKidsAccountAndApplyTheme(currentPlayer);
    updateUserInterfaceProfile();
    loginScreen.style.display = 'none';
    mainMenu.style.display = 'flex';
    bottomNavBar.style.display = 'flex';
    topProfileBadge.style.display = 'flex';
    floatingStoreBtn.style.display = 'flex';
    checkAdminPermissions();
    initChatListener();
}

// 3. دالة فتح نافذة Google الرسمية بالأندرويد أو الويب
async function googleLogin() {
    try {
        if (window.Capacitor && window.Capacitor.isNativePlatform() && window.Capacitor.Plugins && window.Capacitor.Plugins.GoogleAuth) {
            const googleUser = await window.Capacitor.Plugins.GoogleAuth.signIn();
            const credential = firebase.auth.GoogleAuthProvider.credential(googleUser.authentication.idToken);
            let result = await auth.signInWithCredential(credential);
            if (result && result.user) {
                await processGoogleUser(result.user);
            }
        } else {
            const provider = new firebase.auth.GoogleAuthProvider();
            provider.setCustomParameters({ prompt: 'select_account' });

            try {
                let result = await auth.signInWithPopup(provider);
                if (result && result.user) {
                    await processGoogleUser(result.user);
                }
            } catch (error) {
                if (error.code === 'auth/popup-blocked' || 
                    error.code === 'auth/operation-not-supported-in-this-environment' || 
                    error.code === 'auth/popup-closed-by-user') {
                    await auth.signInWithRedirect(provider);
                } else {
                    alert('❌ تعذر تسجيل الدخول عبر Google: ' + error.message);
                }
            }
        }
    } catch (error) {
        console.error("Google Auth error:", error);
        if (error.code !== '12501' && error.message !== 'user canceled') {
            alert('❌ حدث خطأ أثناء الاتصال بحساب Google: ' + (error.message || error));
        }
    }
}

async function loginPlayer() {
    let name = usernameInput.value.trim();
    let pass = passwordInput.value.trim();

    if (!name) { alert('الرجاء إدخال اسم الطيار أو البطل!'); return; }

    const docRef = db.collection("spacePilotsV10").doc(name);
    try {
        let doc = await docRef.get();
        if (doc.exists && doc.data().isBanned) {
            alert('❌ حسابك محظور نهائياً من قبل الإدارة.');
            return;
        }

        if (!doc.exists) {
            currentPilotData = {
                name: name,
                password: pass,
                highScores: {1:0, 2:0, 3:0, 4:0, 5:0, 6:0, 7:0, 8:0, 9:0, 10:0},
                ship: '🛸',
                gems: 1500,
                stars: 3500,
                inventory: [],
                isBanned: false,
                isMuted: false,
                isAdmin: (name === 'admin')
            };
            await docRef.set(currentPilotData);
        } else {
            currentPilotData = doc.data();
            currentPilotData.name = name;
            if (currentPilotData.gems === undefined) currentPilotData.gems = 1500;
            if (currentPilotData.stars === undefined) currentPilotData.stars = 3500;
            if (currentPilotData.inventory === undefined) currentPilotData.inventory = [];
            if (name === 'admin') currentPilotData.isAdmin = true;
        }

        currentPlayer = name;
        localStorage.setItem('currentSpacePilotV10', currentPlayer);

        checkKidsAccountAndApplyTheme(currentPlayer);
        updateUserInterfaceProfile();
        loginScreen.style.display = 'none';
        mainMenu.style.display = 'flex';
        bottomNavBar.style.display = 'flex';
        topProfileBadge.style.display = 'flex';
        floatingStoreBtn.style.display = 'flex';
        checkAdminPermissions();
        initChatListener();
    } catch (error) {
        currentPlayer = name;
        localStorage.setItem('currentSpacePilotV10', currentPlayer);
        checkKidsAccountAndApplyTheme(currentPlayer);
        updateUserInterfaceProfile();
        loginScreen.style.display = 'none';
        mainMenu.style.display = 'flex';
        bottomNavBar.style.display = 'flex';
        topProfileBadge.style.display = 'flex';
        floatingStoreBtn.style.display = 'flex';
        checkAdminPermissions();
    }
}

async function registerNewPlayer() {
    let name = usernameInput.value.trim();
    let pass = passwordInput.value.trim();

    if (!name) {
        alert('الرجاء إدخال اسم الطيار!');
        return;
    }

    const docRef = db.collection("spacePilotsV10").doc(name);
    try {
        let doc = await docRef.get();
        if (doc.exists && doc.data().isBanned) {
            alert('❌ هذا الاسم محظور ولا يمكن التسجيل به.');
            return;
        }

        currentPilotData = {
            name: name,
            password: pass,
            highScores: {1:0, 2:0, 3:0, 4:0, 5:0, 6:0, 7:0, 8:0, 9:0, 10:0},
            ship: '🛸',
            gems: 1500,
            stars: 3500,
            inventory: [],
            isBanned: false,
            isMuted: false,
            isAdmin: (name === 'admin'),
            lastLogin: firebase.firestore.FieldValue.serverTimestamp()
        };

        await docRef.set(currentPilotData);
        currentPlayer = name;
        localStorage.setItem('currentSpacePilotV10', currentPlayer);

        alert('🎉 أهلاً بك في مكتبة الألعاب الفضائية!');
        checkKidsAccountAndApplyTheme(currentPlayer);
        updateUserInterfaceProfile();
        loginScreen.style.display = 'none';
        mainMenu.style.display = 'flex';
        bottomNavBar.style.display = 'flex';
        topProfileBadge.style.display = 'flex';
        floatingStoreBtn.style.display = 'flex';
        checkAdminPermissions();
        initChatListener();
    } catch (error) {
        currentPlayer = name;
        localStorage.setItem('currentSpacePilotV10', currentPlayer);
        checkKidsAccountAndApplyTheme(currentPlayer);
        updateUserInterfaceProfile();
        loginScreen.style.display = 'none';
        mainMenu.style.display = 'flex';
        bottomNavBar.style.display = 'flex';
        topProfileBadge.style.display = 'flex';
        floatingStoreBtn.style.display = 'flex';
        checkAdminPermissions();
    }
}

function loadPlayerDataFromCloud(name, callback) {
    db.collection("spacePilotsV10").doc(name).get().then((doc) => {
        if (doc.exists) { callback(doc.data()); } else { callback(null); }
    }).catch(() => { callback(null); });
}

function savePlayerDataToCloud() {
    if (!currentPlayer) return;
    db.collection("spacePilotsV10").doc(currentPlayer).set(currentPilotData, { merge: true }).catch(() => {});
}

function checkKidsAccountAndApplyTheme(identifier) {
    if (!identifier) return;
    let lowerId = identifier.toLowerCase();
    let isKids = lowerId.includes('child') || lowerId.includes('kid') || lowerId.includes('family') || lowerId.includes('junior') || lowerId.includes('أطفال') || lowerId.includes('طفل') || lowerId.includes('صغير') || lowerId.includes('kids');
    
    if (isKids) {
        document.body.classList.add('kids-theme');
        startKidsFloatingIcons();
    } else {
        document.body.classList.remove('kids-theme');
    }
}

function startKidsFloatingIcons() {
    const container = document.getElementById('game-container');
    const icons = ['🎈', '⭐', '🧸', '🍭', '🎨', '🚀', '🐱', '🦄', '🌈', '⚽', '🍬'];
    setInterval(() => {
        let iconEl = document.createElement('div');
        iconEl.classList.add('kids-floating-icon');
        iconEl.innerText = icons[Math.floor(Math.random() * icons.length)];
        iconEl.style.left = Math.random() * 85 + 'vw';
        iconEl.style.animationDuration = (Math.random() * 2 + 4) + 's';
        container.appendChild(iconEl);
        setTimeout(() => iconEl.remove(), 5000);
    }, 700);
}

function updateUserInterfaceProfile() {
    selectedShipIcon = currentPilotData.ship || '🛸';

    player.innerText = selectedShipIcon;
    welcomeTitle.innerText = `مرحباً بك يا بطل: ${currentPlayer}`;
    userStatusDesc.innerHTML = `الوضع: <span style="color:#2ecc71;">مجاني بالكامل لجميع الأعمار (3-30)</span> | الجواهر: 💎 ${currentPilotData.gems || 0} | النجوم: ⭐ ${currentPilotData.stars || 0}`;
    liveGemsDisplay.innerText = currentPilotData.gems || 0;

    profileAvatarIcon.innerText = selectedShipIcon;
    profileDisplayName.innerText = currentPlayer;
    profileDisplayRank.innerText = (currentPlayer === 'admin' || currentPilotData.isAdmin ? 'مدير النظام 🛡️' : 'متاح للجميع (3-30)');

    const storeWelcome = document.getElementById('store-welcome-msg');
    if (storeWelcome) {
        storeWelcome.innerText = `أهلاً بك يا طيار: ${currentPlayer} ${currentPilotData.isAdmin || currentPlayer === 'admin' ? '(مدير النظام 🛡️)' : ''}`;
    }
    const storeGems = document.getElementById('user-gems-display');
    const storeStars = document.getElementById('user-stars-display');
    if (storeGems) storeGems.innerText = `💎 الجواهر: ${currentPilotData.gems || 0}`;
    if (storeStars) storeStars.innerText = `⭐ النجوم: ${currentPilotData.stars || 0}`;

    if (currentPilotData.inventory) {
        if (currentPilotData.inventory.includes('orion_nebula')) {
            deepSpaceBg.className = 'deep-space-warp bg-orion-nebula';
        } else if (currentPilotData.inventory.includes('milkyway_deep')) {
            deepSpaceBg.className = 'deep-space-warp bg-milkyway-deep';
        }
    }
}

function logoutPlayer() {
    localStorage.removeItem('currentSpacePilotV10');
    currentPlayer = '';
    mainMenu.style.display = 'none';
    bottomNavBar.style.display = 'none';
    topProfileBadge.style.display = 'none';
    floatingStoreBtn.style.display = 'none';
    navAdminBtn.style.display = 'none';
    lordStoreScreen.style.display = 'none';
    loginScreen.style.display = 'flex';
}

function openStoreFromIndex() {
    mainMenu.style.display = 'none';
    bottomNavBar.style.display = 'none';
    topProfileBadge.style.display = 'none';
    floatingStoreBtn.style.display = 'none';
    lordStoreScreen.style.display = 'flex';
    updateUserInterfaceProfile();
}

function closeLordStore() {
    lordStoreScreen.style.display = 'none';
    mainMenu.style.display = 'flex';
    bottomNavBar.style.display = 'flex';
    topProfileBadge.style.display = 'flex';
    floatingStoreBtn.style.display = 'flex';
    updateUserInterfaceProfile();
}

function filterStore(category, btnEl) {
    document.querySelectorAll('.tab-btn').forEach(b => b.classList.remove('active'));
    if (btnEl) btnEl.classList.add('active');

    const headers = document.querySelectorAll('.category-header');
    const cards = document.querySelectorAll('.store-item-card');

    if (category === 'all') {
        headers.forEach(h => h.style.display = 'block');
        cards.forEach(c => c.style.display = 'flex');
    } else {
        headers.forEach(h => {
            if (h.dataset.category === category) h.style.display = 'block';
            else h.style.display = 'none';
        });
        cards.forEach(c => {
            if (c.dataset.category === category) c.style.display = 'flex';
            else c.style.display = 'none';
        });
    }
}

async function buyItem(type, itemId, cost, requiresAdmin = false) {
    let isAdmin = currentPilotData.isAdmin || currentPlayer === 'admin';
    if (requiresAdmin && !isAdmin) {
        alert('❌ هذه المركبة أو الأداة الملكية تتطلب درع وصلاحيات الأدمين (Admin Shield)!');
        return;
    }

    if ((type === 'laser' || type === 'powerup') && (currentPilotData.gems || 0) < cost) {
        alert('❌ رصيدك من الجواهر غير كافٍ!');
        return;
    }

    if ((type === 'background' || type === 'helmet') && (currentPilotData.stars || 0) < cost) {
        alert('❌ رصيدك من النجوم غير كافٍ!');
        return;
    }

    if (!currentPilotData.inventory) currentPilotData.inventory = [];
    if (currentPilotData.inventory.includes(itemId)) {
        alert('⚠️ لقد قمت بشراء هذا العنصر مسبقاً!');
        return;
    }

    if (type === 'laser' || type === 'powerup') currentPilotData.gems -= cost;
    if (type === 'background' || type === 'helmet') currentPilotData.stars -= cost;

    currentPilotData.inventory.push(itemId);

    savePlayerDataToCloud();
    updateUserInterfaceProfile();
    showToast(`🎉 تم شراء العنصر بنجاح وتزامن مع حسابك!`);
}

function openInventory() {
    const container = document.getElementById('inventory-list-container');
    let inv = currentPilotData.inventory || [];
    if (inv.length === 0) {
        container.innerHTML = '<p style="color:#a4b0be; text-align:center;">حقيبتك فارغة حالياً. قم بشراء بعض العناصر لتبدأ مغامرتك!</p>';
    } else {
        container.innerHTML = inv.map(item => `<div style="padding: 5px 0; border-bottom: 1px dashed rgba(0,243,255,0.3);">✨ عنصر ممتلك: <b>${item}</b></div>`).join('');
    }
    document.getElementById('inventory-modal').style.display = 'flex';
}

function closeInventory() {
    document.getElementById('inventory-modal').style.display = 'none';
}

function showToast(msg) {
    const toast = document.getElementById('achievement-toast');
    if (!toast) return;
    toast.innerText = msg;
    toast.classList.add('show');
    setTimeout(() => toast.classList.remove('show'), 3000);
}

function openCockpitSimulation() {
    isPlaying = false;
    isPaused = true;
    topProfileBadge.style.display = 'none';
    floatingStoreBtn.style.display = 'none';
    
    screenTitle.innerText = "🛸 محاكاة قمرة القيادة التفاعلية";
    screenDesc.innerHTML = `<h2 id="sim-timer" style="color: #00f3ff; font-size: 1.6rem;">10</h2><p>استمتع برؤية رادار الفضاء المذهل المصمم لجميع الأعمار!</p>`;
    highScoreText.innerText = `البطل: ${currentPlayer}`;
    startBtn.style.display = 'none';
    gameScreen.style.display = 'flex';

    let timeLeft = 10;
    const timerElement = document.getElementById('sim-timer');
    const simInterval = setInterval(() => {
        timeLeft--;
        if (timerElement) timerElement.innerText = timeLeft;
        if (timeLeft <= 0) {
            clearInterval(simInterval);
            alert('✨ انتهت جولة المحاكاة الترفيهية بنجاح!');
            startBtn.style.display = 'block';
            returnToMenu();
        }
    }, 1000);
}

// أجزاء وضع الشاشة المنقسمة
let splitActive = false;
let splitAnimFrame = null;
let splitSpawnInterval = null;
let p1X = 200, p2X = 200;
let p1Lives = 12, p2Lives = 12;
let p1Score = 0, p2Score = 0;

let p1AutoFire = false, p2AutoFire = false;
let p1FireInterval = null, p2FireInterval = null;
let p1HoldTimer = null, p2HoldTimer = null;
let p1HoldTriggered = false, p2HoldTriggered = false;

function openSplitScreenGame() {
    mainMenu.style.display = 'none';
    bottomNavBar.style.display = 'none';
    topProfileBadge.style.display = 'none';
    floatingStoreBtn.style.display = 'none';
    splitScreenContainer.style.display = 'flex';
    startSplitScreenGame();
}

function startSplitScreenGame() {
    splitActive = true;
    p1Lives = 12; p2Lives = 12;
    p1Score = 0; p2Score = 0;
    
    disableP1AutoFire();
    disableP2AutoFire();

    document.getElementById('p1-lives').innerText = p1Lives;
    document.getElementById('p2-lives').innerText = p2Lives;
    document.getElementById('p1-score').innerText = p1Score;
    document.getElementById('p2-score').innerText = p2Score;

    const rect = splitScreenContainer.getBoundingClientRect();
    p1X = rect.width / 2;
    p2X = rect.width / 2;
    document.getElementById('p1-ship').style.left = p1X + 'px';
    document.getElementById('p2-ship').style.left = p2X + 'px';

    document.querySelectorAll('.split-laser-p1, .split-laser-p2, .split-meteor').forEach(el => el.remove());
    
    if (splitSpawnInterval) clearInterval(splitSpawnInterval);
    splitSpawnInterval = setInterval(spawnSplitMeteor, 1200);

    bindSplitFireButtons();

    cancelAnimationFrame(splitAnimFrame);
    splitGameLoop();
}

function bindSplitFireButtons() {
    const p1Btn = document.getElementById('p1-fire-btn');
    const p2Btn = document.getElementById('p2-fire-btn');

    if (!p1Btn || !p2Btn) return;

    const onP1Down = (e) => {
        if (e) e.preventDefault();
        if (!splitActive) return;
        p1HoldTriggered = false;
        p1HoldTimer = setTimeout(() => {
            p1HoldTriggered = true;
            toggleP1AutoFire();
        }, 350);
    };

    const onP1Up = (e) => {
        if (e) e.preventDefault();
        if (!splitActive) return;
        if (p1HoldTimer) {
            clearTimeout(p1HoldTimer);
            p1HoldTimer = null;
        }
        if (!p1HoldTriggered) {
            if (p1AutoFire) {
                disableP1AutoFire();
            } else {
                fireSplitLaserP1();
            }
        }
    };

    p1Btn.onmousedown = onP1Down;
    p1Btn.onmouseup = onP1Up;
    p1Btn.onmouseleave = onP1Up;
    p1Btn.ontouchstart = onP1Down;
    p1Btn.ontouchend = onP1Up;

    const onP2Down = (e) => {
        if (e) e.preventDefault();
        if (!splitActive) return;
        p2HoldTriggered = false;
        p2HoldTimer = setTimeout(() => {
            p2HoldTriggered = true;
            toggleP2AutoFire();
        }, 350);
    };

    const onP2Up = (e) => {
        if (e) e.preventDefault();
        if (!splitActive) return;
        if (p2HoldTimer) {
            clearTimeout(p2HoldTimer);
            p2HoldTimer = null;
        }
        if (!p2HoldTriggered) {
            if (p2AutoFire) {
                disableP2AutoFire();
            } else {
                fireSplitLaserP2();
            }
        }
    };

    p2Btn.onmousedown = onP2Down;
    p2Btn.onmouseup = onP2Up;
    p2Btn.onmouseleave = onP2Up;
    p2Btn.ontouchstart = onP2Down;
    p2Btn.ontouchend = onP2Up;
}

function toggleP1AutoFire() {
    if (p1AutoFire) { disableP1AutoFire(); } else { enableP1AutoFire(); }
}

function enableP1AutoFire() {
    p1AutoFire = true;
    const btn = document.getElementById('p1-fire-btn');
    if (btn) {
        btn.innerText = '⚡ آلي P1 🔥';
        btn.style.background = 'linear-gradient(45deg, #00cec9, #0984e3)';
        btn.style.boxShadow = '0 0 25px #00f3ff';
    }
    if (!p1FireInterval) { p1FireInterval = setInterval(fireSplitLaserP1, 150); }
}

function disableP1AutoFire() {
    p1AutoFire = false;
    const btn = document.getElementById('p1-fire-btn');
    if (btn) {
        btn.innerText = '⚡ إطلاق P1';
        btn.style.background = 'linear-gradient(45deg, #00f3ff, #0984e3)';
        btn.style.boxShadow = '0 0 12px #00f3ff';
    }
    if (p1FireInterval) { clearInterval(p1FireInterval); p1FireInterval = null; }
}

function toggleP2AutoFire() {
    if (p2AutoFire) { disableP2AutoFire(); } else { enableP2AutoFire(); }
}

function enableP2AutoFire() {
    p2AutoFire = true;
    const btn = document.getElementById('p2-fire-btn');
    if (btn) {
        btn.innerText = '🔥 آلي P2 🔥';
        btn.style.background = 'linear-gradient(45deg, #e17055, #d63031)';
        btn.style.boxShadow = '0 0 25px #ff3838';
    }
    if (!p2FireInterval) { p2FireInterval = setInterval(fireSplitLaserP2, 150); }
}

function disableP2AutoFire() {
    p2AutoFire = false;
    const btn = document.getElementById('p2-fire-btn');
    if (btn) {
        btn.innerText = '🔥 إطلاق P2';
        btn.style.background = 'linear-gradient(45deg, #ff3838, #c0392b)';
        btn.style.boxShadow = '0 0 12px #ff3838';
    }
    if (p2FireInterval) { clearInterval(p2FireInterval); p2FireInterval = null; }
}

function handleSplitTouch(e) {
    if (!splitActive) return;
    const containerRect = splitScreenContainer.getBoundingClientRect();
    for (let i = 0; i < e.touches.length; i++) {
        const touch = e.touches[i];
        if (touch.target.tagName === 'BUTTON') continue;
        const relY = touch.clientY - containerRect.top;
        const relX = touch.clientX - containerRect.left;
        
        if (relY < containerRect.height / 2) {
            p2X = Math.max(30, Math.min(containerRect.width - 30, relX));
            document.getElementById('p2-ship').style.left = p2X + 'px';
        } else {
            p1X = Math.max(30, Math.min(containerRect.width - 30, relX));
            document.getElementById('p1-ship').style.left = p1X + 'px';
        }
    }
}

splitScreenContainer.addEventListener('touchstart', handleSplitTouch, {passive: true});
splitScreenContainer.addEventListener('touchmove', handleSplitTouch, {passive: true});

window.addEventListener('keydown', (e) => {
    if (!splitActive) return;
    const containerRect = splitScreenContainer.getBoundingClientRect();
    if (e.key === 'ArrowLeft') {
        p1X = Math.max(30, p1X - 25);
        document.getElementById('p1-ship').style.left = p1X + 'px';
    } else if (e.key === 'ArrowRight') {
        p1X = Math.min(containerRect.width - 30, p1X + 25);
        document.getElementById('p1-ship').style.left = p1X + 'px';
    } else if (e.key === ' ' || e.code === 'Space') {
        fireSplitLaserP1();
    }

    if (e.key === 'a' || e.key === 'A') {
        p2X = Math.max(30, p2X - 25);
        document.getElementById('p2-ship').style.left = p2X + 'px';
    } else if (e.key === 'd' || e.key === 'D') {
        p2X = Math.min(containerRect.width - 30, p2X + 25);
        document.getElementById('p2-ship').style.left = p2X + 'px';
    } else if (e.key === 'w' || e.key === 'W') {
        fireSplitLaserP2();
    }
});

function fireSplitLaserP1() {
    if (!splitActive) return;
    const laser = document.createElement('div');
    laser.classList.add('split-laser-p1');
    laser.style.left = (p1X - 4) + 'px';
    laser.style.top = (splitScreenContainer.clientHeight - 80) + 'px';
    splitScreenContainer.appendChild(laser);
}

function fireSplitLaserP2() {
    if (!splitActive) return;
    const laser = document.createElement('div');
    laser.classList.add('split-laser-p2');
    laser.style.left = (p2X - 4) + 'px';
    laser.style.top = '70px';
    splitScreenContainer.appendChild(laser);
}

function spawnSplitMeteor() {
    if (!splitActive) return;
    const meteor = document.createElement('div');
    meteor.classList.add('split-meteor');
    meteor.innerText = '☄️';
    const width = splitScreenContainer.clientWidth;
    meteor.style.left = (Math.random() * (width - 40)) + 'px';
    
    if (Math.random() > 0.5) {
        meteor.style.top = '10px';
        meteor.dataset.dir = 'down';
    } else {
        meteor.style.top = (splitScreenContainer.clientHeight - 40) + 'px';
        meteor.dataset.dir = 'up';
    }
    splitScreenContainer.appendChild(meteor);
}

function createSplitExplosionAt(x, y) {
    const exp = document.createElement('div');
    exp.classList.add('explosion');
    exp.style.setProperty('--ex', (x - 38) + 'px');
    exp.style.setProperty('--ey', (y - 38) + 'px');
    splitScreenContainer.appendChild(exp);
    setTimeout(() => exp.remove(), 320);
}

function splitGameLoop() {
    if (!splitActive) return;

    const p1ShipEl = document.getElementById('p1-ship');
    const p2ShipEl = document.getElementById('p2-ship');
    const p1Rect = p1ShipEl.getBoundingClientRect();
    const p2Rect = p2ShipEl.getBoundingClientRect();

    document.querySelectorAll('.split-laser-p1').forEach(laser => {
        let top = parseFloat(laser.style.top);
        top -= 12;
        laser.style.top = top + 'px';
        const lRect = laser.getBoundingClientRect();

        if (lRect.left < p2Rect.right && lRect.right > p2Rect.left && lRect.top < p2Rect.bottom && lRect.bottom > p2Rect.top) {
            p2Lives--;
            p1Score += 100;
            document.getElementById('p2-lives').innerText = p2Lives;
            document.getElementById('p1-score').innerText = p1Score;
            createSplitExplosionAt(p2Rect.left + 20, p2Rect.top + 20);
            laser.remove();
            if (p2Lives <= 0) checkSplitWinner('اللاعب 1 (المجرة الزرقاء)');
        } else if (top < 0) {
            laser.remove();
        }
    });

    document.querySelectorAll('.split-laser-p2').forEach(laser => {
        let top = parseFloat(laser.style.top);
        top += 12;
        laser.style.top = top + 'px';
        const lRect = laser.getBoundingClientRect();

        if (lRect.left < p1Rect.right && lRect.right > p1Rect.left && lRect.top < p1Rect.bottom && lRect.bottom > p1Rect.top) {
            p1Lives--;
            p2Score += 100;
            document.getElementById('p1-lives').innerText = p1Lives;
            document.getElementById('p2-score').innerText = p2Score;
            createSplitExplosionAt(p1Rect.left + 20, p1Rect.top + 20);
            laser.remove();
            if (p1Lives <= 0) checkSplitWinner('اللاعب 2 (المجرة الحمراء)');
        } else if (top > splitScreenContainer.clientHeight) {
            laser.remove();
        }
    });

    document.querySelectorAll('.split-meteor').forEach(meteor => {
        let top = parseFloat(meteor.style.top);
        if (meteor.dataset.dir === 'down') {
            top += 4;
        } else {
            top -= 4;
        }
        meteor.style.top = top + 'px';
        const mRect = meteor.getBoundingClientRect();

        if (mRect.left < p1Rect.right && mRect.right > p1Rect.left && mRect.top < p1Rect.bottom && mRect.bottom > p1Rect.top) {
            p1Lives--;
            document.getElementById('p1-lives').innerText = p1Lives;
            createSplitExplosionAt(p1Rect.left + 20, p1Rect.top + 20);
            meteor.remove();
            if (p1Lives <= 0) checkSplitWinner('اللاعب 2 (المجرة الحمراء)');
        }
        else if (mRect.left < p2Rect.right && mRect.right > p2Rect.left && mRect.top < p2Rect.bottom && mRect.bottom > p2Rect.top) {
            p2Lives--;
            document.getElementById('p2-lives').innerText = p2Lives;
            createSplitExplosionAt(p2Rect.left + 20, p2Rect.top + 20);
            meteor.remove();
            if (p2Lives <= 0) checkSplitWinner('اللاعب 1 (المجرة الزرقاء)');
        } else if (top < -40 || top > splitScreenContainer.clientHeight + 40) {
            meteor.remove();
        }
    });

    if (splitActive) {
        splitAnimFrame = requestAnimationFrame(splitGameLoop);
    }
}

function checkSplitWinner(winnerName) {
    splitActive = false;
    disableP1AutoFire();
    disableP2AutoFire();
    cancelAnimationFrame(splitAnimFrame);
    clearInterval(splitSpawnInterval);

    setTimeout(() => {
        alert(`🎉 انتصر ${winnerName} في صراع المجرّتين!\n\n🏆 النتيجة:\nاللاعب 1: ${p1Score}\nاللاعب 2: ${p2Score}`);
        returnToMenu();
    }, 100);
}

function insertEmoji(e) {
    if (e.target.tagName === 'SPAN') {
        chatTextInput.value += e.target.innerText;
        chatTextInput.focus();
    }
}

async function sendChatMessage(customImgUrl = '') {
    if (currentPilotData.isMuted || currentPilotData.isBanned) {
        alert('❌ تم حظرك أو كتمك من إرسال الرسائل في الشات بواسطة الإدارة.');
        return;
    }

    let msg = chatTextInput.value.trim();
    if (!msg && !customImgUrl) return;

    try {
        await db.collection("spaceChatV10").add({
            sender: currentPlayer,
            rank: (currentPlayer === 'admin' ? 'مدير النظام 🛡️' : 'بطل الفضاء'),
            message: msg,
            image: customImgUrl || '',
            timestamp: firebase.firestore.FieldValue.serverTimestamp()
        });
    } catch (e) {
        let localChats = JSON.parse(localStorage.getItem('spaceLocalChatsV10') || '[]');
        localChats.push({
            sender: currentPlayer,
            rank: (currentPlayer === 'admin' ? 'مدير النظام 🛡️' : 'بطل الفضاء'),
            message: msg,
            image: customImgUrl || '',
            timestamp: new Date().toISOString()
        });
        localStorage.setItem('spaceLocalChatsV10', JSON.stringify(localChats));
        renderChatMessages();
    }

    chatTextInput.value = '';
}

function initChatListener() {
    db.collection("spaceChatV10").orderBy("timestamp", "asc").limit(50).onSnapshot(snapshot => {
        let serverChats = [];
        snapshot.forEach(doc => {
            serverChats.push({ id: doc.id, ...doc.data() });
        });
        renderCloudAndLocalChats(serverChats);
    }, () => {
        renderChatMessages();
    });
}

function renderChatMessages() {
    let localChats = JSON.parse(localStorage.getItem('spaceLocalChatsV10') || '[]');
    renderCloudAndLocalChats(localChats);
}

function renderCloudAndLocalChats(chatsArray) {
    let html = '';
    chatsArray.forEach(c => {
        let isMe = (c.sender === currentPlayer);
        let isAdminUser = (currentPlayer === 'admin' || currentPilotData.isAdmin);
        html += `
            <div class="chat-msg-item ${isMe ? 'my-msg' : ''}">
                <div style="display:flex; justify-content:space-between; margin-bottom:2px; font-size:0.65rem; color:#00f3ff;">
                    <b>${c.sender} (${c.rank || 'عضو'})</b>
                    ${isAdminUser ? `<button onclick="deleteChatMessage('${c.id || ''}')" style="background:#ff3838; border:none; color:white; border-radius:4px; padding:1px 5px; font-size:0.6rem; cursor:pointer;">حذف</button>` : ''}
                </div>
                <div>${c.message || ''}</div>
                ${c.image ? `<img src="${c.image}" class="chat-snapshot-img">` : ''}
            </div>
        `;
    });
    chatMessagesBox.innerHTML = html || '<div style="color:#a4b0be; text-align:center;">لا توجد رسائل بعد... كن أول المتحدثين!</div>';
    chatMessagesBox.scrollTop = chatMessagesBox.scrollHeight;
}

async function deleteChatMessage(msgId) {
    if (!msgId) return;
    try {
        await db.collection("spaceChatV10").doc(msgId).delete();
        alert('🗑️ تم حذف الرسالة بنجاح.');
    } catch (e) {
        alert('❌ تعذر حذف الرسالة.');
    }
}

async function loadAdminUsersList() {
    if (currentPlayer !== 'admin' && !currentPilotData.isAdmin) return;
    adminUsersList.innerHTML = '<p style="color:#00f3ff; font-size:0.75rem;">جاري تحميل القائمة...</p>';
    try {
        let snapshot = await db.collection("spacePilotsV10").get();
        let html = '';
        snapshot.forEach(doc => {
            let u = doc.data();
            html += `
                <div class="admin-user-row">
                    <span><b>${u.name}</b> ${u.isBanned ? '(محظور ❌)' : '(نشط ✅)'}</span>
                    <div>
                        ${u.isBanned ? 
                          `<button class="btn" style="width:auto; padding:3px 8px; font-size:0.65rem; background:#2ecc71;" onclick="setPlayerBanStatus('${u.name}', false)">إلغاء الحظر</button>` : 
                          `<button class="btn btn-red" style="width:auto; padding:3px 8px; font-size:0.65rem;" onclick="setPlayerBanStatus('${u.name}', true)">باند / حظر</button>`
                        }
                    </div>
                </div>
            `;
        });
        adminUsersList.innerHTML = html || '<p style="color:#a4b0be; font-size:0.75rem;">لا توجد حسابات مسجلة.</p>';
    } catch (e) {
        adminUsersList.innerHTML = '<p style="color:#ff3838; font-size:0.75rem;">تعذر جلب المستخدمين.</p>';
    }
}

async function setPlayerBanStatus(username, status) {
    try {
        await db.collection("spacePilotsV10").doc(username).update({
            isBanned: status
        });
        alert(`✅ تم تحديث حالة الحظر للمستخدم: ${username}`);
        loadAdminUsersList();
    } catch (e) {
        alert('❌ حدث خطأ أثناء تنفيذ الحظر.');
    }
}

function takeGameSnapshot() {
    if (!isPlaying) {
        alert('يجب أن تكون داخل اللعبة لالتقاط ومشاركة الصورة!');
        return;
    }
    let canvas = document.createElement('canvas');
    canvas.width = 300; canvas.height = 150;
    let ctx = canvas.getContext('2d');
    ctx.fillStyle = '#0b0c2a'; ctx.fillRect(0, 0, canvas.width, canvas.height);
    ctx.fillStyle = '#00f3ff'; ctx.font = '15px Tahoma';
    ctx.fillText(`لقطة شاشة البطل: ${currentPlayer}`, 18, 38);
    ctx.fillText(`المستوى: ${level} | النتيجة: ${score} ⭐`, 18, 76);
    ctx.fillText(`المركبة: ${selectedShipIcon}`, 18, 114);

    let dataUrl = canvas.toDataURL();
    switchSection('sec-chat', document.querySelectorAll('.nav-item')[2]);
    sendChatMessage();
    sendCustomImageToChat(dataUrl);
}

async function sendCustomImageToChat(imgUrl) {
    try {
        await db.collection("spaceChatV10").add({
            sender: currentPlayer,
            rank: (currentPlayer === 'admin' ? 'مدير النظام 🛡️' : 'بطل الفضاء'),
            message: 'لقطة شاشة من داخل المعركة الفضائية 🎮',
            image: imgUrl,
            timestamp: firebase.firestore.FieldValue.serverTimestamp()
        });
    } catch (e) {}
}

let currentGame = 1, score = 0, lives = 12, level = 1, gameSpeed = 4.2, spawnRate = 650;
let gameAnimFrame = null, itemInterval = null, fireInterval = null;
let isPlaying = false, isPaused = false, hasShield = false;
let firePressTimer = null, isAutoFire = false;

// توليد خلفية النجوم (24 نجمة خفيفة بأداء ثابت)
for (let i = 0; i < 24; i++) {
    let star = document.createElement('div');
    star.classList.add('star-bg');
    star.style.left = Math.random() * 100 + 'vw';
    star.style.top = Math.random() * 100 + 'vh';
    let size = Math.random() * 2 + 1;
    star.style.width = size + 'px'; star.style.height = size + 'px';
    star.style.animationDuration = (Math.random() * 3 + 2.5) + 's';
    gameContainer.appendChild(star);
}

function openShop() {
    mainMenu.style.display = 'none';
    bottomNavBar.style.display = 'none';
    topProfileBadge.style.display = 'none';
    floatingStoreBtn.style.display = 'none';
    shopModal.style.display = 'flex';

    document.querySelectorAll('.ship-option').forEach(o => {
        if (o.innerText === (currentPilotData.ship || '🛸')) {
            o.classList.add('selected');
        } else {
            o.classList.remove('selected');
        }
    });
}

function closeShop() {
    shopModal.style.display = 'none';
    mainMenu.style.display = 'flex';
    bottomNavBar.style.display = 'flex';
    topProfileBadge.style.display = 'flex';
    floatingStoreBtn.style.display = 'flex';
    
    savePlayerDataToCloud();
    updateUserInterfaceProfile();
}

function selectShip(icon, el) {
    selectedShipIcon = icon;
    currentPilotData.ship = icon;
    player.innerText = icon;
    profileAvatarIcon.innerText = icon;
    
    document.querySelectorAll('.ship-option').forEach(o => o.classList.remove('selected'));
    if (el) el.classList.add('selected');
    
    savePlayerDataToCloud();
}

function openGame(gameNum) {
    currentGame = gameNum;
    mainMenu.style.display = 'none';
    bottomNavBar.style.display = 'none';
    topProfileBadge.style.display = 'none';
    floatingStoreBtn.style.display = 'none';
    gameScreen.style.display = 'flex';
    let highScore = (currentPilotData.highScores && currentPilotData.highScores[currentGame]) || 0;
    highScoreText.innerText = `أعلى نتيجة سحابية: ${highScore}`;

    const descriptions = {
        1: "⭐ صائد النجوم والأسطول الفرعوني: اجمع النجوم وواجه مقاتلات حورس وطرادات المرتزقة وزعيم كل مستوى.",
        2: "☄️ تحدي النيازك وكمين المرتزقة: تفادَ العواصف النيزكية واشتبك مع أساطيل المرتزقة المسلحة.",
        3: "🚀 غزو الفضاء السريع: معركة جوية سريعة ضد المراكب الفرعونية ومرتزقة المجرة.",
        4: "💎 جامع الألماس وحراس المعبد: اجمع الألماس الثمين واخترق دفاعات حراس المعبد الذهبي.",
        5: "⚡ حرب الثقوب السوداء: موجات متطورة من السفن الحربية والليزر المزدوج.",
        6: "🛡️ معركة حقول الألغام والطرادات: دمر طرادات أنوبيس المدرعة وحقول الألغام الفضائية.",
        7: "🌀 سباق الثقوب الدودية: سرعة فائقة ومناورات حادة ضد أسراب المقاتلات.",
        8: "🔥 حرب الليزر والصواريخ المتطورة: ابدأ بأسلحة متطورة وصواريخ موجهة ضد أشرس الأساطيل.",
        9: "👑 معركة الزعماء العمالقة: واجه سفن القيادة العملاقة في كل مستوى مباشرة!",
        10: "🔒 معركة الحصار الفضائي الشاملة: ملحمة فضائية متكاملة ضد تحالف المرتزقة والأسطول الفرعوني."
    };

    const titles = {
        1: "⭐ 1. صائد النجوم والأسطول الفرعوني", 2: "☄️ 2. تحدي النيازك وكمين المرتزقة", 3: "🚀 3. غزو الفضاء السريع",
        4: "💎 4. جامع الألماس وحراس المعبد", 5: "⚡ 5. حرب الثقوب السوداء", 6: "🛡️ 6. معركة حقول الألغام والطرادات",
        7: "🌀 7. سباق الثقوب الدودية", 8: "🔥 8. حرب الليزر والصواريخ المتطورة", 9: "👑 9. معركة الزعماء العمالقة (Boss)",
        10: "🔒 10. معركة الحصار الفضائي الشاملة"
    };

    screenTitle.innerText = titles[gameNum];
    screenDesc.innerText = descriptions[gameNum];
}

function clearBattlefieldDOM() {
    playerProjectiles.forEach(p => p.el.remove());
    enemyProjectiles.forEach(p => p.el.remove());
    activeEntities.forEach(e => e.el.remove());
    if (currentBoss && currentBoss.el) currentBoss.el.remove();

    playerProjectiles = [];
    enemyProjectiles = [];
    activeEntities = [];
    currentBoss = null;
    hyperBeamTimer = 0;
    if (hyperBeamEl) hyperBeamEl.style.display = 'none';
    if (bossHud) bossHud.style.display = 'none';

    document.querySelectorAll('.item, .warship-entity, .proj-entity, .explosion, .emp-shockwave, .split-laser-p1, .split-laser-p2, .split-meteor').forEach(el => el.remove());
}

function returnToMenu() {
    isPlaying = false; isPaused = false; isAutoFire = false; splitActive = false;
    disableP1AutoFire(); disableP2AutoFire();
    cancelAnimationFrame(gameAnimFrame); clearInterval(itemInterval); clearInterval(fireInterval);
    cancelAnimationFrame(splitAnimFrame); clearInterval(splitSpawnInterval);

    clearBattlefieldDOM();
    
    gameScreen.style.display = 'none';
    splitScreenContainer.style.display = 'none';
    lordStoreScreen.style.display = 'none';
    ui.style.display = 'none';
    controls.style.display = 'none';
    player.style.display = 'none';
    mainMenu.style.display = 'flex';
    bottomNavBar.style.display = 'flex';
    topProfileBadge.style.display = 'flex';
    floatingStoreBtn.style.display = 'flex';
    checkAdminPermissions();
    updateUserInterfaceProfile();
}

function enableAutoFire() {
    isAutoFire = true;
    fireBtn.classList.add('auto-fire-active');
    fireBtn.innerText = '🔥';
    if (!fireInterval) { fireInterval = setInterval(fireWeapon, 150); }
}

function disableAutoFire() {
    isAutoFire = false;
    fireBtn.classList.remove('auto-fire-active');
    fireBtn.innerText = '⚡';
    clearInterval(fireInterval);
    fireInterval = null;
}

function spawnPlayerProjectile(offsetX, vx, projClass, damage, isHoming = false) {
    if (playerProjectiles.length > 48) return;
    const el = document.createElement('div');
    el.classList.add('proj-entity', projClass);
    const x = playerX + offsetX - 4;
    const y = playerY - 16;
    el.style.transform = `translate3d(${x}px, ${y}px, 0)`;
    gameContainer.appendChild(el);

    playerProjectiles.push({
        el,
        x,
        y,
        w: isHoming ? 12 : 10,
        h: 28,
        vx: vx,
        vy: isHoming ? -10.5 : -13.5,
        damage: damage,
        homing: isHoming
    });
}

function fireWeapon() {
    if (!isPlaying || isPaused) return;

    let inv = currentPilotData.inventory || [];
    let projClass = 'laser-l1';
    let baseDamage = 1;

    if (inv.includes('supernova_gold')) { projClass = 'laser-supernova_gold'; baseDamage = 3; }
    else if (inv.includes('blackhole_purple')) { projClass = 'laser-blackhole_purple'; baseDamage = 3; }
    else if (inv.includes('emerald_quantum')) { projClass = 'laser-emerald_quantum'; baseDamage = 2; }
    else if (inv.includes('lava_red')) { projClass = 'laser-lava_red'; baseDamage = 2; }
    else if (inv.includes('plasma_blue')) { projClass = 'laser-plasma_blue'; baseDamage = 2; }
    else if (currentGame === 8 || currentGame === 10 || weaponTier >= 4) { projClass = 'missile'; baseDamage = 3; }
    else if (weaponTier === 3) { projClass = 'laser-l3'; baseDamage = 2; }
    else if (weaponTier === 2) { projClass = 'laser-l2'; baseDamage = 2; }

    // إطلاق حسب مستوى تطور السلاح (1 إلى 5)
    if (weaponTier === 1) {
        SpaceAudioEngine.laser();
        spawnPlayerProjectile(0, 0, projClass, baseDamage);
    } else if (weaponTier === 2) {
        SpaceAudioEngine.laser();
        spawnPlayerProjectile(-12, 0, projClass, baseDamage);
        spawnPlayerProjectile(12, 0, projClass, baseDamage);
    } else if (weaponTier === 3) {
        SpaceAudioEngine.laser();
        spawnPlayerProjectile(0, 0, projClass, baseDamage);
        spawnPlayerProjectile(-14, -1.6, projClass, baseDamage);
        spawnPlayerProjectile(14, 1.6, projClass, baseDamage);
    } else if (weaponTier === 4) {
        SpaceAudioEngine.laser();
        spawnPlayerProjectile(-10, 0, projClass, baseDamage);
        spawnPlayerProjectile(10, 0, projClass, baseDamage);
        spawnPlayerProjectile(-22, -2.2, 'laser-l1', 1);
        spawnPlayerProjectile(22, 2.2, 'laser-l1', 1);
    } else {
        // LV5: مدفع خماسي + صواريخ موجهة ذاتياً
        SpaceAudioEngine.missile();
        spawnPlayerProjectile(0, 0, projClass, baseDamage);
        spawnPlayerProjectile(-14, -1.2, projClass, baseDamage);
        spawnPlayerProjectile(14, 1.2, projClass, baseDamage);
        spawnPlayerProjectile(-26, -2.5, 'homing-missile', 3, true);
        spawnPlayerProjectile(26, 2.5, 'homing-missile', 3, true);
    }

    // إطلاق صاروخ موجه إضافي لو اللاعب التقط كبسولة صواريخ
    if (homingAmmo > 0 && weaponTier < 5) {
        homingAmmo--;
        SpaceAudioEngine.missile();
        spawnPlayerProjectile(0, 0, 'homing-missile', 4, true);
    }

    // طائرة الدرون المرافقة الذكية من المتجر
    if (inv.includes('ai_drone')) {
        spawnPlayerProjectile(-30, -0.5, 'laser-plasma_blue', 1);
        spawnPlayerProjectile(30, 0.5, 'laser-plasma_blue', 1);
    }
}

function createExplosionEffect(x, y) {
    const exp = document.createElement('div');
    exp.classList.add('explosion');
    exp.style.setProperty('--ex', (x - 38) + 'px');
    exp.style.setProperty('--ey', (y - 38) + 'px');
    gameContainer.appendChild(exp);
    setTimeout(() => exp.remove(), 310);
}

function spawnEnemyProjectile(x, y, vx, vy, boltClass) {
    if (enemyProjectiles.length > 35) return;
    const el = document.createElement('div');
    el.classList.add('proj-entity', boltClass);
    el.style.transform = `translate3d(${x}px, ${y}px, 0)`;
    gameContainer.appendChild(el);

    enemyProjectiles.push({
        el,
        x,
        y,
        w: 9,
        h: 20,
        vx,
        vy
    });
}

function startCurrentGame() {
    SpaceAudioEngine.init();
    syncContainerBounds();

    score = 0;
    lives = 12;
    level = 1;
    weaponTier = (currentGame === 8 || currentGame === 10) ? 3 : 1;
    homingAmmo = (currentGame === 8) ? 12 : 0;
    empCharge = 100;
    beamCharge = 100;
    hyperBeamTimer = 0;
    nextBossScore = (currentGame === 9) ? 40 : 240;
    hasShield = true;
    isAutoFire = false;
    fireBtn.classList.remove('auto-fire-active');
    fireBtn.innerText = '⚡';

    updateSpecialWeaponButtons();

    player.innerText = currentPilotData.ship || selectedShipIcon || '🛸';
    if (hasShield) { player.classList.add('shield-active'); } else { player.classList.remove('shield-active'); }

    let speeds = { 1: 3.6, 2: 4.4, 3: 5.2, 4: 3.8, 5: 4.6, 6: 4.3, 7: 5.5, 8: 4.6, 9: 4.8, 10: 4.8 };
    const rates = { 1: 720, 2: 560, 3: 480, 4: 640, 5: 540, 6: 560, 7: 460, 8: 520, 9: 600, 10: 500 };

    let inv = currentPilotData.inventory || [];
    let speedFactor = inv.includes('time_warp') ? 0.75 : 1.0;

    gameSpeed = (speeds[currentGame] || 4.0) * speedFactor;
    spawnRate = rates[currentGame] || 620;

    scoreDisplay.innerText = score;
    livesDisplay.innerText = lives;
    if (levelDisplay) levelDisplay.innerText = level;
    liveGemsDisplay.innerText = currentPilotData.gems || 0;

    gameScreen.style.display = 'none';
    ui.style.display = 'flex';
    controls.style.display = 'flex';
    player.style.display = 'block';

    playerX = containerW / 2;
    player.style.transform = `translate3d(${playerX - 32}px, ${playerY}px, 0)`;

    isPlaying = true; isPaused = false;
    clearBattlefieldDOM();
    cancelAnimationFrame(gameAnimFrame); clearInterval(itemInterval); clearInterval(fireInterval);
    fireInterval = null;

    showWaveBanner(`⚔️ المستوى 1: هجوم المراكب الفرعونية والمرتزقة!`);
    itemInterval = setInterval(spawnItem, spawnRate);
    lastFrameTime = performance.now();

    function gameLoop(now) {
        if (!isPlaying) return;
        const rawDelta = now - lastFrameTime;
        lastFrameTime = now;
        const dt = Math.min(rawDelta / 16.67, 2.2);

        if (!isPaused) {
            updateGame(dt);
        }
        gameAnimFrame = requestAnimationFrame(gameLoop);
    }
    gameAnimFrame = requestAnimationFrame(gameLoop);
}

function togglePause() {
    if (!isPlaying) return;
    isPaused = !isPaused;
    if (isPaused) {
        if (!isAutoFire) { clearInterval(fireInterval); fireInterval = null; }
        screenTitle.innerText = "⏸️ اللعبة متوقفة مؤقتاً";
        screenDesc.innerText = "خذ أنفاسك واستعد لمواصلة معركة الفضاء!";
        highScoreText.innerText = `المستوى: ${level} | النتيجة الحالية: ${score}`;
        startBtn.innerText = "استئناف اللعب";
        gameScreen.style.display = 'flex';
    } else {
        lastFrameTime = performance.now();
        if (isAutoFire && !fireInterval) { fireInterval = setInterval(fireWeapon, 150); }
        gameScreen.style.display = 'none';
    }
}

function spawnBossForLevel(lvl) {
    if (currentBoss) return;
    SpaceAudioEngine.bossAlert();
    vibrateDevice(90);

    const isPharaohBoss = (lvl % 2 === 1);
    const bossNamesPharaoh = [
        "👑 سفينة القيادة الفرعونية: حورس الأكبر",
        "👑 مدمرة أوزوريس الشمسية العظمى",
        "👑 حارس المعبد الكوني: رع الذهبي"
    ];
    const bossNamesMerc = [
        "☠️ طراد قيادة المرتزقة: فالكيري",
        "☠️ المدمرة السيبرانية: نيميسيس",
        "☠️ إمبراطور المرتزقة المدرع: كراكن"
    ];

    const name = isPharaohBoss
        ? bossNamesPharaoh[Math.floor((lvl / 2)) % bossNamesPharaoh.length]
        : bossNamesMerc[Math.floor(((lvl - 1) / 2)) % bossNamesMerc.length];

    const maxHp = 32 + (lvl * 18);
    const el = document.createElement('div');
    el.classList.add('warship-entity');
    el.innerHTML = isPharaohBoss ? WARSHIP_SVGS.boss_pharaoh : WARSHIP_SVGS.boss_mercenary;

    const w = 152;
    const h = 112;
    const startX = (containerW - w) / 2;
    const startY = -120;
    el.style.transform = `translate3d(${startX}px, ${startY}px, 0)`;
    gameContainer.appendChild(el);

    currentBoss = {
        el,
        name,
        isPharaoh: isPharaohBoss,
        x: startX,
        y: startY,
        targetY: 96,
        w,
        h,
        vx: (1.8 + Math.min(lvl * 0.25, 2.2)),
        hp: maxHp,
        maxHp: maxHp,
        shootTimer: 0,
        summonTimer: 0
    };

    bossNameLabel.innerText = name;
    bossHpText.innerText = "100%";
    bossHpFill.style.width = "100%";
    bossHud.style.display = 'block';
    showWaveBanner(`⚠️ تحذير: اقتراب ${name}!`);
}

function damageBoss(dmg) {
    if (!currentBoss) return;
    currentBoss.hp -= dmg;
    currentBoss.el.classList.add('warship-hit-flash');
    setTimeout(() => { if (currentBoss && currentBoss.el) currentBoss.el.classList.remove('warship-hit-flash'); }, 60);

    const pct = Math.max(0, Math.round((currentBoss.hp / currentBoss.maxHp) * 100));
    bossHpFill.style.width = pct + '%';
    bossHpText.innerText = pct + '%';

    if (currentBoss.hp <= 0) {
        const bx = currentBoss.x + currentBoss.w / 2;
        const by = currentBoss.y + currentBoss.h / 2;
        createExplosionEffect(bx - 25, by);
        createExplosionEffect(bx + 25, by - 15);
        createExplosionEffect(bx, by + 20);
        SpaceAudioEngine.explosion();
        vibrateDevice(110);

        score += 180 + (level * 40);
        scoreDisplay.innerText = score;

        let gemReward = (currentPilotData.inventory || []).includes('gem_multiplier') ? 40 : 25;
        currentPilotData.gems = (currentPilotData.gems || 0) + gemReward;
        currentPilotData.stars = (currentPilotData.stars || 0) + 50;
        liveGemsDisplay.innerText = currentPilotData.gems;
        savePlayerDataToCloud();

        currentBoss.el.remove();
        currentBoss = null;
        bossHud.style.display = 'none';

        level++;
        if (levelDisplay) levelDisplay.innerText = level;
        gameSpeed = Math.min(gameSpeed + 0.35, 8.5);
        weaponTier = Math.min(weaponTier + 1, 5);
        addWeaponEnergy(50, 50);
        nextBossScore = score + 280 + (level * 45);

        showWaveBanner(`🏆 تم تدمير الزعيم! المستوى ${level} + ترقية سلاح LV${weaponTier}`);
    }
}

function spawnWarship(warshipType, customX = null) {
    const el = document.createElement('div');
    el.classList.add('warship-entity');

    let hp = 2;
    let w = 52;
    let h = 48;
    let scoreVal = 30;
    let vy = gameSpeed * 0.78;
    let vx = 0;
    let pattern = 'straight';

    if (warshipType === 'pharaoh_horus') {
        hp = 2 + Math.floor(level / 3);
        w = 54; h = 50; scoreVal = 35;
        vy = gameSpeed * 0.85;
        pattern = 'sine';
    } else if (warshipType === 'pharaoh_anubis') {
        hp = 5 + Math.floor(level / 2);
        w = 64; h = 58; scoreVal = 60;
        vy = gameSpeed * 0.62;
        pattern = 'tracker';
    } else if (warshipType === 'merc_viper') {
        hp = 2 + Math.floor(level / 3);
        w = 52; h = 50; scoreVal = 35;
        vy = gameSpeed * 0.95;
        vx = (Math.random() > 0.5 ? 1 : -1) * 1.6;
        pattern = 'zigzag';
    } else if (warshipType === 'merc_dreadnought') {
        hp = 6 + Math.floor(level / 2);
        w = 66; h = 56; scoreVal = 70;
        vy = gameSpeed * 0.58;
        pattern = 'sine_slow';
    }

    el.innerHTML = `
        <div class="hp-bar-mini"><div class="hp-bar-mini-fill"></div></div>
        ${WARSHIP_SVGS[warshipType]}
    `;

    const x = customX !== null ? customX : Math.random() * (containerW - w - 16) + 8;
    const y = -65;
    el.style.transform = `translate3d(${x}px, ${y}px, 0)`;
    gameContainer.appendChild(el);

    activeEntities.push({
        el,
        hpBarEl: el.querySelector('.hp-bar-mini-fill'),
        x,
        y,
        baseX: x,
        w,
        h,
        vx,
        vy,
        type: 'warship',
        warshipType,
        hp,
        maxHp: hp,
        scoreVal,
        pattern,
        phase: Math.random() * Math.PI * 2,
        shootTimer: Math.random() * 60,
        stunTimer: 0
    });
}

function spawnPickupOrMeteor(kind) {
    const el = document.createElement('div');
    el.classList.add('item');
    const w = 42;
    const h = 42;
    const x = Math.random() * (containerW - w - 16) + 8;
    const y = -48;

    let icon = '⭐';
    let scoreVal = 15;
    if (kind === 'star') { icon = '⭐'; scoreVal = 20; }
    else if (kind === 'meteor') { icon = '☄️'; scoreVal = 15; }
    else if (kind === 'heart') { icon = '❤️'; }
    else if (kind === 'shield') { icon = '🛡️'; }
    else if (kind === 'gem') { icon = '💎'; }
    else if (kind === 'weapon_up') { icon = '⚡'; }
    else if (kind === 'homing_pack') { icon = '🚀'; }

    el.innerText = icon;
    el.style.transform = `translate3d(${x}px, ${y}px, 0)`;
    gameContainer.appendChild(el);

    activeEntities.push({
        el,
        x,
        y,
        w,
        h,
        vx: kind === 'meteor' ? (Math.random() - 0.5) * 1.4 : 0,
        vy: gameSpeed * (kind === 'meteor' ? 1.05 : 0.85),
        type: kind,
        hp: 1,
        maxHp: 1,
        scoreVal,
        stunTimer: 0
    });
}

function spawnItem() {
    if (!isPlaying || isPaused) return;
    if (activeEntities.length > 26) return;

    if (!currentBoss && score >= nextBossScore) {
        spawnBossForLevel(level);
        return;
    }

    const rand = Math.random();

    if (currentBoss) {
        if (rand < 0.36) spawnPickupOrMeteor('star');
        else if (rand < 0.54) spawnPickupOrMeteor('weapon_up');
        else if (rand < 0.70) spawnPickupOrMeteor('homing_pack');
        else if (rand < 0.84) spawnPickupOrMeteor('shield');
        else if (rand < 0.93) spawnPickupOrMeteor('heart');
        else spawnPickupOrMeteor('gem');
        return;
    }

    if (rand < 0.18) {
        spawnWarship('pharaoh_horus');
    } else if (rand < 0.33) {
        spawnWarship('merc_viper');
    } else if (rand < 0.44) {
        spawnWarship('pharaoh_anubis');
    } else if (rand < 0.54) {
        spawnWarship('merc_dreadnought');
    } else if (rand < 0.72) {
        spawnPickupOrMeteor('star');
    } else if (rand < 0.83) {
        spawnPickupOrMeteor('meteor');
    } else if (rand < 0.88) {
        spawnPickupOrMeteor('weapon_up');
    } else if (rand < 0.92) {
        spawnPickupOrMeteor('homing_pack');
    } else if (rand < 0.96) {
        spawnPickupOrMeteor('shield');
    } else if (rand < 0.985) {
        spawnPickupOrMeteor('heart');
    } else {
        spawnPickupOrMeteor('gem');
    }
}

function damagePlayer() {
    if (hasShield) {
        hasShield = false;
        player.classList.remove('shield-active');
        SpaceAudioEngine.hit();
        vibrateDevice(35);
        showWaveBanner("🛡️ الدرع امتص الضربة!");
    } else {
        lives--;
        livesDisplay.innerText = lives;
        if (weaponTier > 1) weaponTier--;
        triggerShake();
        SpaceAudioEngine.explosion();
        vibrateDevice(65);
        if (lives <= 0) gameOver();
    }
}

function findNearestTarget(x, y) {
    if (currentBoss) {
        return { x: currentBoss.x + currentBoss.w / 2, y: currentBoss.y + currentBoss.h / 2 };
    }
    let best = null;
    let bestDist = Infinity;
    for (let i = 0; i < activeEntities.length; i++) {
        const ent = activeEntities[i];
        if (ent.type !== 'warship' && ent.type !== 'meteor') continue;
        const cx = ent.x + ent.w / 2;
        const cy = ent.y + ent.h / 2;
        if (cy > y) continue; // استهداف الأهداف التي أمام الصاروخ فقط
        const dist = Math.hypot(cx - x, cy - y);
        if (dist < bestDist) {
            bestDist = dist;
            best = { x: cx, y: cy };
        }
    }
    return best;
}

function updateGame(dt) {
    const pHitX = playerX - 20;
    const pHitY = playerY + 10;
    const pHitW = 40;
    const pHitH = 42;

    // 0. تحديث الشعاع الكوني المستمر (Hyper-Beam) إن كان مفعّلاً
    if (hyperBeamTimer > 0) {
        hyperBeamTimer -= dt;
        beamTickTimer += dt;
        if (hyperBeamEl) {
            hyperBeamEl.style.transform = `translate3d(${playerX - 17}px, 0, 0)`;
        }

        if (beamTickTimer >= 8) {
            beamTickTimer = 0;
            const beamLeft = playerX - 22;
            const beamRight = playerX + 22;

            if (currentBoss && currentBoss.x < beamRight && currentBoss.x + currentBoss.w > beamLeft) {
                damageBoss(2);
                SpaceAudioEngine.hit();
            }

            for (let j = activeEntities.length - 1; j >= 0; j--) {
                const ent = activeEntities[j];
                if ((ent.type === 'warship' || ent.type === 'meteor') &&
                    ent.x < beamRight && ent.x + ent.w > beamLeft && ent.y < playerY) {
                    ent.hp -= 3;
                    if (ent.hp <= 0) {
                        createExplosionEffect(ent.x + ent.w / 2, ent.y + ent.h / 2);
                        score += ent.scoreVal;
                        scoreDisplay.innerText = score;
                        ent.el.remove();
                        activeEntities.splice(j, 1);
                    }
                }
            }
        }

        if (hyperBeamTimer <= 0 && hyperBeamEl) {
            hyperBeamEl.style.display = 'none';
        }
    }

    // 1. تحديث قذائف اللاعب (بما فيها الصواريخ الموجهة ذاتياً)
    for (let i = playerProjectiles.length - 1; i >= 0; i--) {
        const proj = playerProjectiles[i];

        if (proj.homing) {
            const target = findNearestTarget(proj.x, proj.y);
            if (target) {
                const dx = target.x - proj.x;
                const dy = target.y - proj.y;
                const len = Math.max(1, Math.hypot(dx, dy));
                const desiredVx = (dx / len) * 11;
                const desiredVy = (dy / len) * 11;
                proj.vx += (desiredVx - proj.vx) * 0.14 * dt;
                proj.vy += (desiredVy - proj.vy) * 0.14 * dt;
            }
        }

        proj.x += proj.vx * dt;
        proj.y += proj.vy * dt;

        if (proj.y < -40 || proj.x < -25 || proj.x > containerW + 25) {
            proj.el.remove();
            playerProjectiles.splice(i, 1);
            continue;
        }

        proj.el.style.transform = `translate3d(${proj.x}px, ${proj.y}px, 0)`;
        let hitSomething = false;

        // فحص التصادم مع زعيم المستوى (Boss)
        if (currentBoss) {
            if (proj.x < currentBoss.x + currentBoss.w - 10 &&
                proj.x + proj.w > currentBoss.x + 10 &&
                proj.y < currentBoss.y + currentBoss.h - 12 &&
                proj.y + proj.h > currentBoss.y + 10) {

                hitSomething = true;
                SpaceAudioEngine.hit();
                addWeaponEnergy(2, 2);
                damageBoss(proj.damage);
            }
        }

        // فحص التصادم مع المراكب الحربية والنيازك
        if (!hitSomething) {
            for (let j = activeEntities.length - 1; j >= 0; j--) {
                const ent = activeEntities[j];
                if (ent.type !== 'warship' && ent.type !== 'meteor') continue;

                if (proj.x < ent.x + ent.w &&
                    proj.x + proj.w > ent.x &&
                    proj.y < ent.y + ent.h &&
                    proj.y + proj.h > ent.y) {

                    ent.hp -= proj.damage;
                    hitSomething = true;

                    if (ent.hp <= 0) {
                        createExplosionEffect(ent.x + ent.w / 2, ent.y + ent.h / 2);
                        SpaceAudioEngine.explosion();
                        vibrateDevice(22);
                        score += ent.scoreVal;
                        scoreDisplay.innerText = score;
                        addWeaponEnergy(ent.type === 'warship' ? 9 : 4, ent.type === 'warship' ? 8 : 3);

                        // احتمالية إسقاط ترقية سلاح أو صواريخ موجهة أو جوهرة
                        if (ent.type === 'warship' && Math.random() < 0.25) {
                            const dropRoll = Math.random();
                            const dropKind = dropRoll < 0.4 ? 'weapon_up' : (dropRoll < 0.75 ? 'homing_pack' : 'gem');
                            spawnPickupOrMeteor(dropKind);
                        }

                        ent.el.remove();
                        activeEntities.splice(j, 1);
                    } else {
                        SpaceAudioEngine.hit();
                        if (ent.hpBarEl) {
                            ent.hpBarEl.style.width = Math.max(0, (ent.hp / ent.maxHp) * 100) + '%';
                        }
                        ent.el.classList.add('warship-hit-flash');
                        setTimeout(() => { if (ent.el) ent.el.classList.remove('warship-hit-flash'); }, 60);
                    }
                    break;
                }
            }
        }

        if (hitSomething) {
            proj.el.remove();
            playerProjectiles.splice(i, 1);
        }
    }

    // 2. تحديث حركة وهجمات زعيم المستوى (Boss)
    if (currentBoss) {
        if (currentBoss.y < currentBoss.targetY) {
            currentBoss.y += 2.2 * dt;
        } else {
            currentBoss.x += currentBoss.vx * dt;
            if (currentBoss.x <= 10 || currentBoss.x + currentBoss.w >= containerW - 10) {
                currentBoss.vx *= -1;
            }
        }
        currentBoss.el.style.transform = `translate3d(${currentBoss.x}px, ${currentBoss.y}px, 0)`;

        currentBoss.shootTimer += dt;
        const fireCooldown = Math.max(45, 95 - level * 5);
        if (currentBoss.shootTimer >= fireCooldown) {
            currentBoss.shootTimer = 0;
            const centerX = currentBoss.x + currentBoss.w / 2;
            const bottomY = currentBoss.y + currentBoss.h - 10;

            SpaceAudioEngine.enemyLaser();
            spawnEnemyProjectile(centerX - 6, bottomY, 0, 5.4, 'enemy-bolt-boss');
            spawnEnemyProjectile(centerX - 24, bottomY - 8, -1.7, 5.0, 'enemy-bolt-boss');
            spawnEnemyProjectile(centerX + 14, bottomY - 8, 1.7, 5.0, 'enemy-bolt-boss');
        }

        currentBoss.summonTimer += dt;
        if (currentBoss.hp < currentBoss.maxHp * 0.55 && currentBoss.summonTimer > 260 && activeEntities.length < 6) {
            currentBoss.summonTimer = 0;
            spawnWarship(currentBoss.isPharaoh ? 'pharaoh_horus' : 'merc_viper', 25);
            spawnWarship(currentBoss.isPharaoh ? 'pharaoh_horus' : 'merc_viper', containerW - 80);
        }
    }

    // 3. تحديث المراكب الحربية والنيازك والعناصر
    for (let i = activeEntities.length - 1; i >= 0; i--) {
        const ent = activeEntities[i];

        // إذا كانت المركبة مشلولة بالنبضة EMP
        if (ent.stunTimer && ent.stunTimer > 0) {
            ent.stunTimer -= dt;
            continue;
        }

        ent.phase = (ent.phase || 0) + 0.05 * dt;

        if (ent.pattern === 'sine') {
            ent.y += ent.vy * dt;
            ent.x = Math.max(8, Math.min(containerW - ent.w - 8, ent.baseX + Math.sin(ent.phase) * 42));
        } else if (ent.pattern === 'sine_slow') {
            ent.y += ent.vy * dt;
            ent.x = Math.max(8, Math.min(containerW - ent.w - 8, ent.baseX + Math.sin(ent.phase * 0.7) * 30));
        } else if (ent.pattern === 'zigzag') {
            ent.y += ent.vy * dt;
            ent.x += ent.vx * dt;
            if (ent.x <= 8 || ent.x >= containerW - ent.w - 8) ent.vx *= -1;
        } else if (ent.pattern === 'tracker') {
            ent.y += ent.vy * dt;
            const diffX = playerX - (ent.x + ent.w / 2);
            ent.x += Math.sign(diffX) * Math.min(Math.abs(diffX), 1.1 * dt);
        } else {
            ent.x += (ent.vx || 0) * dt;
            ent.y += ent.vy * dt;
        }

        ent.el.style.transform = `translate3d(${ent.x}px, ${ent.y}px, 0)`;

        if (ent.type === 'warship' && ent.y > 40 && ent.y < containerH - 230) {
            ent.shootTimer += dt;
            const threshold = (ent.warshipType === 'pharaoh_anubis' || ent.warshipType === 'merc_dreadnought') ? 105 : 135;
            if (ent.shootTimer >= threshold) {
                ent.shootTimer = 0;
                const sx = ent.x + ent.w / 2 - 4;
                const sy = ent.y + ent.h;
                if (ent.warshipType.startsWith('pharaoh')) {
                    spawnEnemyProjectile(sx, sy, 0, gameSpeed + 2.6, 'enemy-bolt-pharaoh');
                } else {
                    spawnEnemyProjectile(sx, sy, 0, gameSpeed + 3.0, 'enemy-bolt-merc');
                }
            }
        }

        // فحص التصادم مع اللاعب
        if (ent.x < pHitX + pHitW &&
            ent.x + ent.w > pHitX &&
            ent.y < pHitY + pHitH &&
            ent.y + ent.h > pHitY) {

            let inv = currentPilotData.inventory || [];
            if (ent.type === 'star') {
                score += ent.scoreVal * 2;
                scoreDisplay.innerText = score;
                addWeaponEnergy(6, 6);
                SpaceAudioEngine.powerup();
            } else if (ent.type === 'heart') {
                lives++;
                livesDisplay.innerText = lives;
                SpaceAudioEngine.powerup();
            } else if (ent.type === 'shield') {
                hasShield = true;
                player.classList.add('shield-active');
                SpaceAudioEngine.powerup();
            } else if (ent.type === 'weapon_up') {
                weaponTier = Math.min(weaponTier + 1, 5);
                score += 40;
                scoreDisplay.innerText = score;
                addWeaponEnergy(15, 15);
                SpaceAudioEngine.powerup();
                showWaveBanner(`⚡ ترقية أسلحة المركبة إلى LV${weaponTier}!`);
            } else if (ent.type === 'homing_pack') {
                homingAmmo += 15;
                score += 50;
                scoreDisplay.innerText = score;
                SpaceAudioEngine.powerup();
                showWaveBanner(`🚀 ذخيرة 15 صاروخ موجه ذاتياً!`);
            } else if (ent.type === 'gem') {
                let gemGain = inv.includes('gem_multiplier') ? 20 : 10;
                currentPilotData.gems = (currentPilotData.gems || 0) + gemGain;
                liveGemsDisplay.innerText = currentPilotData.gems;
                addWeaponEnergy(10, 10);
                SpaceAudioEngine.powerup();
                savePlayerDataToCloud();
            } else {
                createExplosionEffect(ent.x + ent.w / 2, ent.y + ent.h / 2);
                damagePlayer();
            }

            ent.el.remove();
            activeEntities.splice(i, 1);
            continue;
        }

        if (ent.y > containerH + 60) {
            ent.el.remove();
            activeEntities.splice(i, 1);
        }
    }

    // 4. تحديث قذائف العدو
    for (let i = enemyProjectiles.length - 1; i >= 0; i--) {
        const ep = enemyProjectiles[i];
        ep.x += ep.vx * dt;
        ep.y += ep.vy * dt;

        if (ep.y > containerH + 30 || ep.x < -20 || ep.x > containerW + 20) {
            ep.el.remove();
            enemyProjectiles.splice(i, 1);
            continue;
        }

        ep.el.style.transform = `translate3d(${ep.x}px, ${ep.y}px, 0)`;

        if (ep.x < pHitX + pHitW &&
            ep.x + ep.w > pHitX &&
            ep.y < pHitY + pHitH &&
            ep.y + ep.h > pHitY) {
            createExplosionEffect(ep.x, ep.y);
            damagePlayer();
            ep.el.remove();
            enemyProjectiles.splice(i, 1);
        }
    }
}

function triggerShake() {
    gameContainer.classList.add('shake');
    setTimeout(() => gameContainer.classList.remove('shake'), 280);
}

function gameOver() {
    isPlaying = false; disableAutoFire();
    cancelAnimationFrame(gameAnimFrame); clearInterval(itemInterval);
    clearBattlefieldDOM();

    if (currentPlayer) {
        if (!currentPilotData.highScores) currentPilotData.highScores = {};
        if (score > (currentPilotData.highScores[currentGame] || 0)) {
            currentPilotData.highScores[currentGame] = score;
        }
        savePlayerDataToCloud();
    }

    let highScore = (currentPilotData.highScores && currentPilotData.highScores[currentGame]) || 0;
    screenTitle.innerText = "🏆 أحسنت صنعاً يا بطل الفضاء!";
    screenDesc.innerHTML = `البطل: <b>${currentPlayer}</b><br>المستوى الذي وصلت إليه: <b>${level}</b><br>نقاطك: <b>${score}</b><br>رقمك القياسي: <b>${highScore}</b>`;
    highScoreText.innerText = `رصيد الجواهر المجانية: 💎 ${currentPilotData.gems}`;
    startBtn.innerText = "العب مرة أخرى";
    gameScreen.style.display = 'flex';
}

// السحب الخاص بزر FAB المتجر
let isDraggingFab = false;
let fabStartTouchX = 0, fabStartTouchY = 0;
let fabStartLeft = 0, fabStartTop = 0;
let fabHasDragged = false;

function initFabDrag() {
    const fab = document.getElementById('floating-store-btn');
    if (!fab) return;

    const onDragStart = (e) => {
        isDraggingFab = true;
        fabHasDragged = false;
        const clientX = e.touches ? e.touches[0].clientX : e.clientX;
        const clientY = e.touches ? e.touches[0].clientY : e.clientY;
        
        fabStartTouchX = clientX;
        fabStartTouchY = clientY;
        
        const rect = fab.getBoundingClientRect();
        const containerRect = gameContainer.getBoundingClientRect();

        fabStartLeft = rect.left - containerRect.left;
        fabStartTop = rect.top - containerRect.top;

        fab.style.position = 'absolute';
        fab.style.bottom = 'auto';
        fab.style.right = 'auto';
        fab.style.left = fabStartLeft + 'px';
        fab.style.top = fabStartTop + 'px';
    };

    const onDragMove = (e) => {
        if (!isDraggingFab) return;
        const clientX = e.touches ? e.touches[0].clientX : e.clientX;
        const clientY = e.touches ? e.touches[0].clientY : e.clientY;

        const deltaX = clientX - fabStartTouchX;
        const deltaY = clientY - fabStartTouchY;

        if (Math.abs(deltaX) > 5 || Math.abs(deltaY) > 5) {
            fabHasDragged = true;
        }

        const containerRect = gameContainer.getBoundingClientRect();
        let newLeft = fabStartLeft + deltaX;
        let newTop = fabStartTop + deltaY;

        newLeft = Math.max(10, Math.min(containerRect.width - 66, newLeft));
        newTop = Math.max(10, Math.min(containerRect.height - 66, newTop));

        fab.style.left = newLeft + 'px';
        fab.style.top = newTop + 'px';
    };

    const onDragEnd = () => {
        isDraggingFab = false;
    };

    fab.addEventListener('touchstart', onDragStart, { passive: true });
    window.addEventListener('touchmove', onDragMove, { passive: true });
    window.addEventListener('touchend', onDragEnd);

    fab.addEventListener('mousedown', onDragStart);
    window.addEventListener('mousemove', onDragMove);
    window.addEventListener('mouseup', onDragEnd);

    fab.addEventListener('click', (e) => {
        if (fabHasDragged) {
            e.stopImmediatePropagation();
            e.preventDefault();
            fabHasDragged = false;
        }
    }, true);
}

// دمج معالج زر الرجوع الخارجي وتجهيز إضافة Google Auth
document.addEventListener('DOMContentLoaded', () => {
    initFabDrag();

    if (window.Capacitor && window.Capacitor.Plugins && window.Capacitor.Plugins.GoogleAuth) {
        window.Capacitor.Plugins.GoogleAuth.initialize({
            clientId: '382519802983-2fbeclnmfvs335qgu6tpdk4tmsg4r8om.apps.googleusercontent.com',
            scopes: ['profile', 'email'],
            grantOfflineAccess: true
        });
    }

    if (window.Capacitor && window.Capacitor.Plugins && window.Capacitor.Plugins.App) {
        window.Capacitor.Plugins.App.addListener('backButton', () => {
            const invModal = document.getElementById('inventory-modal');
            if (invModal && invModal.style.display !== 'none') {
                closeInventory();
            } else if (lordStoreScreen && lordStoreScreen.style.display !== 'none') {
                closeLordStore();
            } else if (isPlaying || splitActive) {
                returnToMenu();
            } else if (shopModal.style.display !== 'none') {
                closeShop();
            } else if (mainMenu.style.display !== 'none') {
                window.Capacitor.Plugins.App.minimizeApp();
            }
        });
    }
});

// تسجيل الـ Service Worker
if ('serviceWorker' in navigator) {
    window.addEventListener('load', () => {
        navigator.serviceWorker.register('./sw.js').then((registration) => {
            registration.update();
        }).catch((err) => {});
    });
}
