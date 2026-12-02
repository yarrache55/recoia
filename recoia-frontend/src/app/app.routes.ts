import { Routes } from '@angular/router';
import { adminGuard, authGuard, guestGuard } from './core/guards';
import { StudentShell } from './layout/student-shell/student-shell';
import { AdminShell } from './layout/admin-shell/admin-shell';
import { Login } from './pages/login/login';
import { Signup } from './pages/signup/signup';
import { Home } from './pages/home/home';
import { Explore } from './pages/explore/explore';
import { BookPage } from './pages/book/book-page';
import { Favorites } from './pages/favorites/favorites';
import { Profile } from './pages/profile/profile';
import { Dashboard } from './pages/admin/dashboard/dashboard';
import { Catalogue } from './pages/admin/catalogue/catalogue';

/**
 * URL -> page.
 * The guards protect the pages (logged in? admin?). The gateway checks the same rules on the server.
 */
export const routes: Routes = [
  { path: 'login', component: Login, canActivate: [guestGuard], title: 'Log in' },
  { path: 'signup', component: Signup, canActivate: [guestGuard], title: 'Create an account' },

  {
    path: 'admin',
    component: AdminShell,
    canActivate: [adminGuard],
    children: [
      { path: '', component: Dashboard, title: 'Admin · Dashboard' },
      { path: 'catalogue', component: Catalogue, title: 'Admin · Catalogue' }
    ]
  },

  {
    path: '',
    component: StudentShell,
    canActivate: [authGuard],
    children: [
      { path: '', component: Home, title: 'For you' },
      { path: 'explore', component: Explore, title: 'Explore the catalogue' },
      { path: 'books/:id', component: BookPage, title: 'Book' },
      { path: 'favorites', component: Favorites, title: 'My favorites' },
      { path: 'profile', component: Profile, title: 'My profile' }
    ]
  },

  { path: '**', redirectTo: '' }
];
