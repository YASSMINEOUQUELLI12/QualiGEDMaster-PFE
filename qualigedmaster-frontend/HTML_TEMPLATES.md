# Templates HTML pour Angular 20

Cet environnement bloque les fichiers .html car il est conçu pour React. Voici le contenu exact à copier dans vos fichiers .html Angular :

---

## 📄 welcome.component.html

Créez le fichier `src/app/components/welcome/welcome.component.html` avec ce contenu :

```html
<div class="welcome-container">
  <div class="welcome-content">
    <div class="hero-section">
      <div class="logo-container">
        <img src="/assets/images/logo.jpeg" alt="QualiGEDMaster Logo" class="logo">
      </div>

      <h1 class="welcome-title">Bienvenue sur QualiGEDMaster</h1>
      <p class="welcome-subtitle">
        Votre solution professionnelle de gestion électronique de documents.
        <br>Sécurisée, performante et intuitive.
      </p>

      <div class="doc-showcase">
        <img src="/assets/images/doc.jpg" alt="Gestion documentaire" />
      </div>

      <div class="cta-buttons">
        <a routerLink="/login" class="btn btn-primary">Se connecter</a>
        <a routerLink="/register" class="btn btn-secondary">Créer un compte</a>
      </div>
    </div>

    <div class="features-section">
      <div class="feature-card" *ngFor="let feature of features">
        <span class="feature-icon">{{ feature.icon }}</span>
        <h3 class="feature-title">{{ feature.title }}</h3>
        <p class="feature-description">{{ feature.description }}</p>
      </div>
    </div>
  </div>
</div>
```

---

## 📄 dashboard.component.html

Créez le fichier `src/app/components/dashboard/dashboard.component.html` avec ce contenu :

```html
<div class="dashboard-container">
  <!-- Header -->
  <div class="dashboard-header">
    <div class="header-left">
      <img src="/assets/images/logo.jpeg" alt="QualiGEDMaster" class="logo-small">
      <div class="header-title">
        <h1>Tableau de Bord</h1>
        <p>QualiGEDMaster</p>
      </div>
    </div>
    <div class="header-right">
      <div class="user-info">
        <p class="user-name">{{ userName }}</p>
        <p class="user-role">Administrateur</p>
      </div>
      <button class="btn-logout" (click)="logout()">Déconnexion</button>
    </div>
  </div>

  <!-- Statistiques -->
  <div class="stats-grid">
    <div class="stat-card" *ngFor="let stat of stats">
      <div class="stat-header">
        <span class="stat-icon">{{ stat.icon }}</span>
        <span class="stat-change" [class.up]="stat.trend === 'up'" [class.down]="stat.trend === 'down'">
          {{ stat.change }}
        </span>
      </div>
      <div class="stat-label">{{ stat.label }}</div>
      <h2 class="stat-value">{{ stat.value }}</h2>
    </div>
  </div>

  <!-- Actions Rapides -->
  <div class="quick-actions">
    <h2 class="section-title">Actions Rapides</h2>
    <div class="actions-grid">
      <div class="action-btn" *ngFor="let action of quickActions" (click)="onQuickAction(action.action)">
        <span class="action-icon">{{ action.icon }}</span>
        <p class="action-label">{{ action.label }}</p>
      </div>
    </div>
  </div>

  <!-- Documents et Activité -->
  <div class="content-grid">
    <!-- Documents Récents -->
    <div class="documents-section">
      <h2 class="section-title">Documents Récents</h2>
      <div class="documents-list">
        <div class="document-item" *ngFor="let doc of recentDocuments" (click)="onDocumentClick(doc)">
          <span class="doc-icon">{{ getFileIcon(doc.type) }}</span>
          <div class="doc-info">
            <p class="doc-name">{{ doc.name }}</p>
            <div class="doc-meta">
              <span>{{ doc.type }}</span>
              <span>{{ doc.size }}</span>
              <span>{{ doc.date }}</span>
            </div>
          </div>
          <span class="doc-status" [ngClass]="getStatusClass(doc.status)">
            {{ doc.status }}
          </span>
        </div>
      </div>
    </div>

    <!-- Activité Récente -->
    <div class="activity-section">
      <h2 class="section-title">Activité Récente</h2>
      <div class="activity-list">
        <div class="activity-item" *ngFor="let activity of recentActivities">
          <div class="activity-dot"></div>
          <div class="activity-content">
            <p class="activity-action">{{ activity.action }}</p>
            <p class="activity-document">{{ activity.document }}</p>
            <div class="activity-meta">
              <span>{{ activity.user }}</span> • <span>{{ activity.time }}</span>
            </div>
          </div>
        </div>
      </div>
    </div>
  </div>
</div>
```

---

## 📄 app.component.html

Créez le fichier `src/app/app.component.html` avec ce contenu :

```html
<div class="app-container">
  <router-outlet></router-outlet>

  <footer class="footer-glass">
    <p>© 2024 QualiGEDMaster. Tous droits réservés.</p>
  </footer>
</div>
```

---

## 📄 login.component.html

Créez le fichier `src/app/components/login/login.component.html` avec ce contenu :

```html
<div class="login-container">
  <div class="glass-card">
    <div class="logo-container">
      <img src="/assets/images/logo.jpeg" alt="QualiGEDMaster Logo" class="logo">
    </div>

    <h1 class="title">Connexion</h1>
    <p class="subtitle">Accédez à votre espace QualiGEDMaster</p>

    <div class="doc-image-container">
      <img src="/assets/images/doc.jpg" alt="Documents" class="doc-image">
    </div>

    <form (ngSubmit)="onSubmit()" class="login-form">
      <div class="form-group">
        <label for="email">Email</label>
        <input
          type="email"
          id="email"
          name="email"
          [(ngModel)]="email"
          placeholder="votre@email.com"
          required
          class="form-input"
        >
      </div>

      <div class="form-group">
        <label for="password">Mot de passe</label>
        <div class="password-wrapper">
          <input
            [type]="showPassword ? 'text' : 'password'"
            id="password"
            name="password"
            [(ngModel)]="password"
            placeholder="••••••••"
            required
            class="form-input"
          >
          <button
            type="button"
            class="toggle-password"
            (click)="togglePasswordVisibility()"
          >
            {{ showPassword ? '👁️' : '👁️‍🗨️' }}
          </button>
        </div>
      </div>

      <button type="submit" class="btn-submit">Se connecter</button>

      <div class="register-link">
        <p>Pas encore de compte ? <a routerLink="/register">S'inscrire</a></p>
      </div>
    </form>
  </div>
</div>
```

---

## 📄 register.component.html

Créez le fichier `src/app/components/register/register.component.html` avec ce contenu :

```html
<div class="register-container">
  <div class="glass-card">
    <div class="logo-container">
      <img src="/assets/images/logo.jpeg" alt="QualiGEDMaster Logo" class="logo">
    </div>

    <h1 class="title">Inscription</h1>
    <p class="subtitle">Créez votre compte QualiGEDMaster</p>

    <div class="doc-image-container">
      <img src="/assets/images/doc.jpg" alt="Documents" class="doc-image">
    </div>

    <form (ngSubmit)="onSubmit()" class="register-form">
      <div class="form-group">
        <label for="fullName">Nom complet</label>
        <input
          type="text"
          id="fullName"
          name="fullName"
          [(ngModel)]="fullName"
          placeholder="Jean Dupont"
          required
          class="form-input"
        >
      </div>

      <div class="form-group">
        <label for="email">Email</label>
        <input
          type="email"
          id="email"
          name="email"
          [(ngModel)]="email"
          placeholder="votre@email.com"
          required
          class="form-input"
        >
      </div>

      <div class="form-group">
        <label for="password">Mot de passe</label>
        <div class="password-wrapper">
          <input
            [type]="showPassword ? 'text' : 'password'"
            id="password"
            name="password"
            [(ngModel)]="password"
            placeholder="••••••••"
            required
            minlength="8"
            class="form-input"
          >
          <button
            type="button"
            class="toggle-password"
            (click)="togglePasswordVisibility()"
          >
            {{ showPassword ? '👁️' : '👁️‍🗨️' }}
          </button>
        </div>
      </div>

      <div class="form-group">
        <label for="confirmPassword">Confirmer le mot de passe</label>
        <div class="password-wrapper">
          <input
            [type]="showConfirmPassword ? 'text' : 'password'"
            id="confirmPassword"
            name="confirmPassword"
            [(ngModel)]="confirmPassword"
            placeholder="••••••••"
            required
            minlength="8"
            class="form-input"
          >
          <button
            type="button"
            class="toggle-password"
            (click)="toggleConfirmPasswordVisibility()"
          >
            {{ showConfirmPassword ? '👁️' : '👁️‍🗨️' }}
          </button>
        </div>
      </div>

      <button type="submit" class="btn-submit">S'inscrire</button>

      <div class="login-link">
        <p>Déjà un compte ? <a routerLink="/login">Se connecter</a></p>
      </div>
    </form>
  </div>
</div>
```

---

## ✅ Checklist d'installation

1. [ ] Créer le projet Angular : `ng new qualigedmaster --routing --style=css --standalone`
2. [ ] Copier les 3 images dans `src/assets/images/`
3. [ ] Créer les dossiers `components/welcome/`, `components/login/`, `components/register/` et `components/dashboard/`
4. [ ] Copier tous les fichiers .ts depuis ce projet
5. [ ] Copier tous les fichiers .css depuis ce projet
6. [ ] Créer les 5 fichiers .html avec le contenu ci-dessus
7. [ ] Lancer : `ng serve`

## 🎯 Navigation

- **/** → Redirige vers `/welcome`
- **/welcome** → Page d'accueil avec présentation
- **/login** → Connexion
- **/register** → Inscription
- **/dashboard** → Tableau de bord (après connexion)

## 🔗 Flux d'authentification suggéré

1. L'utilisateur arrive sur `/welcome`
2. Clique sur "Se connecter" → `/login`
3. Après authentification réussie → Redirection vers `/dashboard`

Les fichiers TypeScript et CSS ont déjà été créés dans ce projet. Vous devez simplement les copier dans votre projet Angular local.
