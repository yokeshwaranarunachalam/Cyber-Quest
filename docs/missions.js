// Exact Java Mission Controllers & GameManager State Machine Port for Browser WebGL Edition
// Mirrors: PhishingMission.java, FirewallMission.java, EncryptionMission.java, GameManager.java

export const PHISHING_CHALLENGES = [
  {
    id: "EMAIL_01",
    senderName: "PayPal Security Alert",
    senderEmail: "security@paypa1-verify.com",
    subject: "URGENT: Suspicious Account Login Detected",
    linkOrAttachment: "http://paypa1-verify.com/login/auth",
    body: "Your account was logged in from an unauthorized location in Moscow. Click below immediately to verify your identity within 24 hours or your balance will be permanently frozen.",
    phishing: true,
    explanation: "PHISHING INDICATORS: Lookalike domain spoofing ('paypa1' uses the digit '1'), artificial coercive urgency ('24 hours'), and an insecure external login link."
  },
  {
    id: "EMAIL_02",
    senderName: "CyberQuest IT Helpdesk",
    senderEmail: "it-helpdesk@cyberquest-corp.org",
    subject: "Scheduled VPN Gateway Maintenance - Saturday 02:00 UTC",
    linkOrAttachment: "None (Internal Knowledgebase KB-8041)",
    body: "Routine security certificate rotation will occur this Saturday at 02:00 UTC. VPN sessions may drop for up to 5 minutes. No action or credential verification is required from staff.",
    phishing: false,
    explanation: "LEGITIMATE INDICATORS: Sent from authentic corporate domain (@cyberquest-corp.org), demands zero credential entry or urgency, and references an official internal KB document."
  },
  {
    id: "EMAIL_03",
    senderName: "Mark Vance - CEO Office",
    senderEmail: "ceo-office@cyberquest-exec.com",
    subject: "Quick task before board meeting",
    linkOrAttachment: "None",
    body: "Are you at your desk? I am stuck in an offsite executive meeting and need you to purchase 5 Apple gift cards ($200 each) for urgent client gifts. Email the redemption codes directly to this thread ASAP.",
    phishing: true,
    explanation: "PHISHING INDICATORS: Executive impersonation (CEO fraud/BEC), lookalike external domain (@cyberquest-exec.com), urgent bypass of standard procurement, and gift card request."
  },
  {
    id: "EMAIL_04",
    senderName: "People Operations",
    senderEmail: "people-ops@cyberquest-corp.org",
    subject: "Updated 2026 Workplace Guidelines & Holiday Schedule",
    linkOrAttachment: "Intranet Employee Portal (Signed)",
    body: "The revised workplace guidelines and official holiday calendar for 2026 have been posted to the employee intranet. Please review the updated schedule at your convenience.",
    phishing: false,
    explanation: "LEGITIMATE INDICATORS: Verified corporate domain, informational non-coercive tone, no external credential harvester, and directs to standard internal portal."
  },
  {
    id: "EMAIL_05",
    senderName: "Accounts Receivable",
    senderEmail: "billing@cloudhost-invoicing.net",
    subject: "OVERDUE INVOICE #INV-92841 - Immediate Payment Required",
    linkOrAttachment: "Invoice_92841_OVERDUE.docm (Macro-Enabled)",
    body: "Attached is overdue invoice #INV-92841 for corporate cloud services. Please open the document and click 'Enable Macros' to generate your payment voucher and avoid legal collections.",
    phishing: true,
    explanation: "PHISHING INDICATORS: Weaponized attachment (.docm macro-enabled document), third-party external domain, threatening legal collections, and request to bypass Office macro protection."
  },
  {
    id: "EMAIL_06",
    senderName: "Microsoft 365 Cloud Security",
    senderEmail: "no-reply@sharepoint-access-portal.com",
    subject: "Encrypted Document Shared: Confidential_Q4_Financials.pdf",
    linkOrAttachment: "https://sharepoint-access-portal.com/auth/login.php",
    body: "A confidential financial audit has been shared with you via SharePoint Online. You must authenticate with your corporate Microsoft 365 credentials on the portal to decrypt and view.",
    phishing: true,
    explanation: "PHISHING INDICATORS: Generic cloud branding impersonation, suspicious non-Microsoft domain (@sharepoint-access-portal.com), and external credential harvester disguised as document viewer."
  }
];

export const FIREWALL_CHALLENGES = [
  {
    id: "PKT_01",
    sourceIp: "185.220.101.44 (External Tor Relay)",
    destinationIp: "10.10.0.5 (Internal Auth Server)",
    port: 22,
    protocol: "TCP / SSH",
    activity: "47 failed root login attempts detected within 12 seconds from untrusted external ASN.",
    malicious: true,
    explanation: "MALICIOUS (PORT 22 SSH): Automated brute-force credential stuffing against administrative SSH. Rule: Block external ingress to management ports."
  },
  {
    id: "PKT_02",
    sourceIp: "10.10.2.14 (Internal Workstation)",
    destinationIp: "10.10.0.8 (Microservices Gateway)",
    port: 443,
    protocol: "TCP / HTTPS",
    activity: "Standard encrypted REST API queries with verified corporate mutual-TLS certificates.",
    malicious: false,
    explanation: "LEGITIMATE (PORT 443 HTTPS): Routine encrypted internal business application traffic with valid corporate certificates. Rule: Allow authenticated TLS microservices."
  },
  {
    id: "PKT_03",
    sourceIp: "91.214.124.88 (Unverified Public IP)",
    destinationIp: "10.10.1.20 (Database Host)",
    port: 3389,
    protocol: "TCP / RDP",
    activity: "Inbound Remote Desktop protocol connection attempt from foreign commercial hosting provider.",
    malicious: true,
    explanation: "MALICIOUS (PORT 3389 RDP): Direct public Remote Desktop access to mission-critical database host. Rule: Block public RDP exposure to prevent lateral compromise."
  },
  {
    id: "PKT_04",
    sourceIp: "10.10.0.1 (Domain Controller)",
    destinationIp: "129.6.15.28 (time.nist.gov)",
    port: 123,
    protocol: "UDP / NTP",
    activity: "Periodic UDP clock synchronization query to authorized NIST Stratum-1 time tier.",
    malicious: false,
    explanation: "LEGITIMATE (PORT 123 NTP): Standard network time synchronization with authoritative time source. Rule: Allow outbound time synchronization."
  },
  {
    id: "PKT_05",
    sourceIp: "10.10.2.88 (Finance Workstation)",
    destinationIp: "194.26.29.112 (Known C2 Node)",
    port: 4444,
    protocol: "TCP / Reverse Shell",
    activity: "High-frequency outbound TCP beaconing transmitting interactive command prompt strings.",
    malicious: true,
    explanation: "MALICIOUS (PORT 4444 METASPLOIT/C2): Outbound interactive reverse shell connection to adversary infrastructure. Rule: Block and isolate compromised endpoint."
  },
  {
    id: "PKT_06",
    sourceIp: "10.10.1.15 (Web App Cluster)",
    destinationIp: "10.10.1.20 (PostgreSQL Primary)",
    port: 5432,
    protocol: "TCP / PostgreSQL",
    activity: "Authorized transactional SQL queries over segmented internal backend database VLAN.",
    malicious: false,
    explanation: "LEGITIMATE (PORT 5432 POSTGRES): Expected database transactions originating strictly from whitelisted application cluster. Rule: Permit intra-VLAN application traffic."
  },
  {
    id: "PKT_07",
    sourceIp: "10.10.2.105 (Compromised Host)",
    destinationIp: "10.10.0.0/24 (Subnet Broadcast)",
    port: 445,
    protocol: "TCP / SMB",
    activity: "Rapid sequential SYN sweep on TCP 445 querying IPC$ administrative shares across all hosts.",
    malicious: true,
    explanation: "MALICIOUS (PORT 445 SMB): Internal worm propagation and lateral movement scanning for vulnerable SMB shares. Rule: Block workstation-to-workstation SMB."
  },
  {
    id: "PKT_08",
    sourceIp: "10.10.2.40 (Engineering Host)",
    destinationIp: "8.8.8.8 (Public DNS)",
    port: 53,
    protocol: "UDP / DNS",
    activity: "Anomalous burst of 1,200 base64-encoded subdomains (e.g., dGVzdC4...exfil.xyz) in 5 seconds.",
    malicious: true,
    explanation: "MALICIOUS (PORT 53 DNS TUNNEL): High-entropy DNS exfiltration anomaly bypassing boundary inspection. Rule: Block unregistered dynamic DNS lookups."
  }
];

export const ENCRYPTION_CHALLENGES = [
  {
    id: "CRYPTO_01",
    puzzleType: "CAESAR_SHIFT",
    title: "CAESAR SHIFT CIPHER — INTERCEPTED KEYWORD",
    prompt: "CIPHERTEXT: FDW   (ENCRYPTED USING CAESAR SHIFT +3)",
    hint: "KEY RULE: SHIFT EACH LETTER BACK 3 PLACES (-3) TO DECRYPT",
    options: ["DOG", "CAT", "KEY"],
    correctIndex: 1,
    explanation: "CAESAR (-3): F->C, D->A, W->T RECOVERS PLAINTEXT 'CAT'. CAESAR SHIFT IS A MONOALPHABETIC CIPHER EASILY BROKEN BY FREQUENCY OR EXHAUSTIVE 25-SHIFT SEARCH."
  },
  {
    id: "CRYPTO_02",
    puzzleType: "CAESAR_SHIFT",
    title: "CAESAR SHIFT CIPHER — VAULT DOOR CODE",
    prompt: "CIPHERTEXT: VDIH   (ENCRYPTED USING CAESAR SHIFT +3)",
    hint: "KEY RULE: SHIFT BACK 3 LETTERS (-3)   (EXAMPLE: F->C, D->A, W->T)",
    options: ["SAFE", "LOCK", "HACK"],
    correctIndex: 0,
    explanation: "CAESAR (-3): V->S, D->A, I->F, H->E DECRYPTS TO 'SAFE'. NEVER RELY ON STATIC CAESAR OFFSETS TO PROTECT PRODUCTION SECRETS."
  },
  {
    id: "CRYPTO_03",
    puzzleType: "SUBSTITUTION_KEY",
    title: "SYMBOL SUBSTITUTION CIPHER — TOKEN RECOVERY",
    prompt: "ENCODED TOKEN: $3CUR3-V@ULT-0P$",
    hint: "KEY TABLE: A=@   E=3   S=$   O=0",
    options: ["SECURE-VAULT-OPS", "SECRET-VAULT-OPS", "SERVER-VALUE-OPS"],
    correctIndex: 0,
    explanation: "SUBSTITUTION DECODE: $=$->S, 3->E, @->A, 0->O TURNS '$3CUR3-V@ULT-0P$' INTO 'SECURE-VAULT-OPS'. SIMPLE CHARACTER SUBSTITUTION STILL PRESERVES WORD PATTERNS."
  },
  {
    id: "CRYPTO_04",
    puzzleType: "SUBSTITUTION_KEY",
    title: "ATBASH REVERSE-ALPHABET SUBSTITUTION",
    prompt: "ENCODED PASSPHRASE: EZFOG",
    hint: "ATBASH KEY: A<->Z  E<->V  F<->U  G<->T  L<->O",
    options: ["GUARD", "PROXY", "VAULT"],
    correctIndex: 2,
    explanation: "ATBASH REFLECTION: E->V, Z->A, F->U, O->L, G->T RECOVERS 'VAULT'. ATBASH MAPS THE N-TH LETTER FROM THE START TO THE N-TH LETTER FROM THE END."
  },
  {
    id: "CRYPTO_05",
    puzzleType: "ENCRYPTION_CONCEPT",
    title: "APPLIED CRYPTOGRAPHY — ASYMMETRIC CONFIDENTIALITY",
    prompt: "YOU MUST SEND A CONFIDENTIAL REPORT TO ALICE OVER AN UNTRUSTED NETWORK WITHOUT PRE-SHARING ANY SECRET KEY.",
    hint: "CHOOSE THE SECURE ASYMMETRIC KEY PROTOCOL",
    options: [
      "ENCRYPT WITH ALICE PUBLIC KEY (SHE USES PRIVATE)",
      "ENCRYPT WITH YOUR PRIVATE KEY (ANYONE CAN READ)",
      "ATTACH SYMMETRIC AES KEY IN PLAINTEXT HEADER"
    ],
    correctIndex: 0,
    explanation: "ASYMMETRIC CONFIDENTIALITY: DATA ENCRYPTED WITH ALICE'S PUBLIC KEY CAN ONLY BE DECRYPTED BY ALICE'S MATCHING PRIVATE KEY, SOLVING KEY DISTRIBUTION."
  },
  {
    id: "CRYPTO_06",
    puzzleType: "ENCRYPTION_CONCEPT",
    title: "APPLIED CRYPTOGRAPHY — CREDENTIAL STORAGE",
    prompt: "HOW SHOULD THE DIGITAL VAULT AUTHENTICATION SERVICE STORE USER PASSWORDS INSIDE ITS DATABASE?",
    hint: "SELECT THE DEFENSE THAT PREVENTS PLAINTEXT RECOVERY",
    options: [
      "SALTED ONE-WAY HASH (ARGON2 / BCRYPT)",
      "CAESAR SHIFT WITH STATIC GLOBAL OFFSET",
      "REVERSIBLE AES WITH SHARED STATIC KEY"
    ],
    correctIndex: 0,
    explanation: "HASHING VS ENCRYPTION: PASSWORDS MUST BE HASHED ONE-WAY WITH A UNIQUE RANDOM SALT (ARGON2/BCRYPT) SO STOLEN DATABASE DUMPS CANNOT BE DECRYPTED."
  }
];

export class PhishingMission {
  constructor() {
    this.challenges = PHISHING_CHALLENGES;
    this.reset();
  }
  reset() {
    this.state = "INSPECTING";
    this.currentIndex = 0;
    this.score = 0;
    this.baseScore = 0;
    this.correctCount = 0;
    this.incorrectCount = 0;
    this.lastAnswerCorrect = false;
    this.completionBonus = 0;
    this.flawlessBonus = 0;
  }
  submitDecision(playerChosePhishing) {
    if (this.state !== "INSPECTING") return;
    const ch = this.getCurrentChallenge();
    const correct = playerChosePhishing === ch.phishing;
    this.lastAnswerCorrect = correct;
    if (correct) {
      this.correctCount++;
      this.baseScore += 100;
    } else {
      this.incorrectCount++;
      this.baseScore = Math.max(0, this.baseScore - 25);
    }
    this.score = this.baseScore;
    this.state = "FEEDBACK";
  }
  advance() {
    if (this.state !== "FEEDBACK") return;
    if (this.currentIndex + 1 < this.challenges.length) {
      this.currentIndex++;
      this.state = "INSPECTING";
    } else {
      this.state = "SUMMARY";
      if (this.isPassed()) {
        this.completionBonus = 200;
        if (this.incorrectCount === 0) this.flawlessBonus = 100;
        this.score = this.baseScore + this.completionBonus + this.flawlessBonus;
      }
    }
  }
  isPassed() {
    return this.baseScore >= 420;
  }
  getPercentageScore() {
    return Math.min(100, Math.round((this.baseScore / 600) * 100));
  }
  getCurrentChallenge() {
    return this.challenges[this.currentIndex];
  }
}

export class FirewallMission {
  constructor() {
    this.challenges = FIREWALL_CHALLENGES;
    this.totalMaliciousCount = 5;
    this.reset();
  }
  reset() {
    this.state = "INSPECTING";
    this.currentIndex = 0;
    this.score = 0;
    this.baseScore = 0;
    this.correctCount = 0;
    this.incorrectCount = 0;
    this.maliciousBlockedCount = 0;
    this.lastAnswerCorrect = false;
    this.completionBonus = 0;
    this.flawlessBonus = 0;
  }
  submitDecision(playerChoseBlock) {
    if (this.state !== "INSPECTING") return;
    const ch = this.getCurrentChallenge();
    const correct = playerChoseBlock === ch.malicious;
    this.lastAnswerCorrect = correct;
    if (correct) {
      this.correctCount++;
      this.baseScore += 100;
      if (ch.malicious) this.maliciousBlockedCount++;
    } else {
      this.incorrectCount++;
      this.baseScore = Math.max(0, this.baseScore - 25);
    }
    this.score = this.baseScore;
    this.state = "FEEDBACK";
  }
  advance() {
    if (this.state !== "FEEDBACK") return;
    if (this.currentIndex + 1 < this.challenges.length) {
      this.currentIndex++;
      this.state = "INSPECTING";
    } else {
      this.state = "SUMMARY";
      if (this.isPassed()) {
        this.completionBonus = 200;
        if (this.incorrectCount === 0) this.flawlessBonus = 100;
        this.score = this.baseScore + this.completionBonus + this.flawlessBonus;
      }
    }
  }
  isPassed() {
    return this.baseScore >= 560;
  }
  getPercentageScore() {
    return Math.min(100, Math.round((this.baseScore / 800) * 100));
  }
  getCurrentChallenge() {
    return this.challenges[this.currentIndex];
  }
}

export class EncryptionMission {
  constructor() {
    this.challenges = ENCRYPTION_CHALLENGES;
    this.reset();
  }
  reset() {
    this.state = "INSPECTING";
    this.currentIndex = 0;
    this.score = 0;
    this.baseScore = 0;
    this.correctCount = 0;
    this.incorrectCount = 0;
    this.lastAnswerCorrect = false;
    this.lastSelectedOptionIndex = -1;
    this.vaultUnlocked = false;
    this.completionBonus = 0;
    this.flawlessBonus = 0;
  }
  submitOption(optionIndex) {
    if (this.state !== "INSPECTING" || optionIndex < 0 || optionIndex > 2) return;
    const ch = this.getCurrentChallenge();
    this.lastSelectedOptionIndex = optionIndex;
    const correct = optionIndex === ch.correctIndex;
    this.lastAnswerCorrect = correct;
    if (correct) {
      this.correctCount++;
      this.baseScore += 100;
    } else {
      this.incorrectCount++;
      this.baseScore = Math.max(0, this.baseScore - 25);
    }
    this.score = this.baseScore;
    this.state = "FEEDBACK";
  }
  advance() {
    if (this.state !== "FEEDBACK") return;
    if (this.currentIndex + 1 < this.challenges.length) {
      this.currentIndex++;
      this.state = "INSPECTING";
    } else {
      this.state = "SUMMARY";
      if (this.isPassed()) {
        this.vaultUnlocked = true;
        this.completionBonus = 200;
        if (this.incorrectCount === 0) this.flawlessBonus = 100;
        this.score = this.baseScore + this.completionBonus + this.flawlessBonus;
      } else {
        this.vaultUnlocked = false;
      }
    }
  }
  isPassed() {
    return this.baseScore >= 420;
  }
  getPercentageScore() {
    return Math.min(100, Math.round((this.baseScore / 600) * 100));
  }
  getCurrentChallenge() {
    return this.challenges[this.currentIndex];
  }
}

export class GameManager {
  constructor() {
    this.phishingMission = new PhishingMission();
    this.firewallMission = new FirewallMission();
    this.encryptionMission = new EncryptionMission();
    this.currentState = "START_MENU";
    this.activeStationId = null;
    this.lives = 3;
    this.level1Unlocked = true;
    this.level2Unlocked = false;
    this.level3Unlocked = false;
    this.level1Completed = false;
    this.level2Completed = false;
    this.level3Completed = false;
    this.level1BestScore = 0;
    this.level2BestScore = 0;
    this.level3BestScore = 0;
    this.level1BestCorrect = 0;
    this.level1BestIncorrect = 0;
    this.level2BestCorrect = 0;
    this.level2BestIncorrect = 0;
    this.level3BestCorrect = 0;
    this.level3BestIncorrect = 0;
    this.level1AttemptProcessed = false;
    this.level2AttemptProcessed = false;
    this.level3AttemptProcessed = false;
    this.roomDirty = true;
  }

  startNewGame() {
    this.phishingMission.reset();
    this.firewallMission.reset();
    this.encryptionMission.reset();
    this.activeStationId = null;
    this.lives = 3;
    this.level1Unlocked = true;
    this.level2Unlocked = false;
    this.level3Unlocked = false;
    this.level1Completed = false;
    this.level2Completed = false;
    this.level3Completed = false;
    this.level1BestScore = 0;
    this.level2BestScore = 0;
    this.level3BestScore = 0;
    this.level1BestCorrect = 0;
    this.level1BestIncorrect = 0;
    this.level2BestCorrect = 0;
    this.level2BestIncorrect = 0;
    this.level3BestCorrect = 0;
    this.level3BestIncorrect = 0;
    this.level1AttemptProcessed = false;
    this.level2AttemptProcessed = false;
    this.level3AttemptProcessed = false;
    this.roomDirty = true;
    this.currentState = "BRIEFING";
  }

  enterBriefing() { this.currentState = "BRIEFING"; }
  beginExploration() { this.currentState = "EXPLORING"; }

  openStation(station) {
    if (!station || !this.canAccessStation(station.id)) return false;
    this.activeStationId = station.id;
    this.currentState = "MISSION_PANEL";
    return true;
  }

  closeMissionPanel() {
    this.evaluateActiveMissionOutcome();
    this.activeStationId = null;
    this.currentState = "EXPLORING";
  }

  togglePause() {
    if (this.currentState === "EXPLORING") this.currentState = "PAUSED";
    else if (this.currentState === "PAUSED") this.currentState = "EXPLORING";
  }

  finishGame() {
    this.evaluateActiveMissionOutcome();
    this.activeStationId = null;
    this.currentState = "FINAL_RESULTS";
  }

  evaluateActiveMissionOutcome() {
    if (this.phishingMission.state === "INSPECTING") {
      this.level1AttemptProcessed = false;
    } else if (this.phishingMission.state === "SUMMARY" && !this.level1AttemptProcessed) {
      this.level1AttemptProcessed = true;
      if (this.phishingMission.isPassed()) {
        this.level1Completed = true;
        this.level2Unlocked = true;
        if (this.phishingMission.score >= this.level1BestScore) {
          this.level1BestScore = this.phishingMission.score;
          this.level1BestCorrect = this.phishingMission.correctCount;
          this.level1BestIncorrect = this.phishingMission.incorrectCount;
        }
        this.roomDirty = true;
      } else {
        this.lives = Math.max(0, this.lives - 1);
        if (!this.level1Completed && this.level1BestCorrect === 0 && this.level1BestIncorrect === 0) {
          this.level1BestCorrect = this.phishingMission.correctCount;
          this.level1BestIncorrect = this.phishingMission.incorrectCount;
        }
      }
    }

    if (this.firewallMission.state === "INSPECTING") {
      this.level2AttemptProcessed = false;
    } else if (this.firewallMission.state === "SUMMARY" && !this.level2AttemptProcessed) {
      this.level2AttemptProcessed = true;
      if (this.firewallMission.isPassed()) {
        this.level2Completed = true;
        this.level3Unlocked = true;
        if (this.firewallMission.score >= this.level2BestScore) {
          this.level2BestScore = this.firewallMission.score;
          this.level2BestCorrect = this.firewallMission.correctCount;
          this.level2BestIncorrect = this.firewallMission.incorrectCount;
        }
        this.roomDirty = true;
      } else {
        this.lives = Math.max(0, this.lives - 1);
        if (!this.level2Completed && this.level2BestCorrect === 0 && this.level2BestIncorrect === 0) {
          this.level2BestCorrect = this.firewallMission.correctCount;
          this.level2BestIncorrect = this.firewallMission.incorrectCount;
        }
      }
    }

    if (this.encryptionMission.state === "INSPECTING") {
      this.level3AttemptProcessed = false;
    } else if (this.encryptionMission.state === "SUMMARY" && !this.level3AttemptProcessed) {
      this.level3AttemptProcessed = true;
      if (this.encryptionMission.isPassed()) {
        this.level3Completed = true;
        if (this.encryptionMission.score >= this.level3BestScore) {
          this.level3BestScore = this.encryptionMission.score;
          this.level3BestCorrect = this.encryptionMission.correctCount;
          this.level3BestIncorrect = this.encryptionMission.incorrectCount;
        }
        this.roomDirty = true;
      } else {
        this.lives = Math.max(0, this.lives - 1);
        if (!this.level3Completed && this.level3BestCorrect === 0 && this.level3BestIncorrect === 0) {
          this.level3BestCorrect = this.encryptionMission.correctCount;
          this.level3BestIncorrect = this.encryptionMission.incorrectCount;
        }
      }
    }
  }

  canAccessStation(id) {
    if (id === "CYBER_LAB_TERMINAL") return this.level1Unlocked;
    if (id === "FIREWALL_CONTROL_STATION") return this.level2Unlocked;
    if (id === "DIGITAL_VAULT_TERMINAL") return this.level3Unlocked;
    return false;
  }

  isStationCompleted(id) {
    if (id === "CYBER_LAB_TERMINAL") return this.level1Completed;
    if (id === "FIREWALL_CONTROL_STATION") return this.level2Completed;
    if (id === "DIGITAL_VAULT_TERMINAL") return this.level3Completed;
    return false;
  }

  getTotalScore() {
    return this.level1BestScore + this.level2BestScore + this.level3BestScore;
  }

  getTotalCorrect() {
    return this.level1BestCorrect + this.level2BestCorrect + this.level3BestCorrect;
  }

  getTotalIncorrect() {
    return this.level1BestIncorrect + this.level2BestIncorrect + this.level3BestIncorrect;
  }

  getCompletedCount() {
    return (this.level1Completed ? 1 : 0) + (this.level2Completed ? 1 : 0) + (this.level3Completed ? 1 : 0);
  }

  areAllLevelsCompleted() {
    return this.level1Completed && this.level2Completed && this.level3Completed;
  }

  evaluateRank() {
    if (this.areAllLevelsCompleted() && this.getTotalScore() >= 1800) {
      return { id: "CYBER_GUARDIAN", label: "CYBER GUARDIAN", tier: "TIER S // MASTER ANALYST", color: "#fbbf24" };
    }
    if ((this.level1Completed && this.level2Completed) || this.areAllLevelsCompleted()) {
      return { id: "SECURITY_DEFENDER", label: "SECURITY DEFENDER", tier: "TIER A // SENIOR DEFENDER", color: "#38bdf8" };
    }
    if (this.level1Completed) {
      return { id: "CYBER_EXPLORER", label: "CYBER EXPLORER", tier: "TIER B // FIELD OPERATIVE", color: "#34d399" };
    }
    return { id: "RECRUIT", label: "RECRUIT", tier: "TIER C // TRAINEE", color: "#94a3b8" };
  }
}
