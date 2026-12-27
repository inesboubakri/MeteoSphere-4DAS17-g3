import { TestBed } from '@angular/core/testing';
import { AuthService } from './auth.service';

describe('AuthService', () => {
  let auth: AuthService;

  beforeEach(() => {
    TestBed.configureTestingModule({
      providers: [AuthService]
    });

    auth = TestBed.inject(AuthService);
  });

  it('démarre sans utilisateur connecté', () => {
    expect(auth.isLoggedIn()).toBe(false);
    expect(auth.currentUser()).toBeNull();
  });

  it('retourne /app par défaut', () => {
    expect(auth.homeUrl()).toBe('/app');
  });

  it('ne retourne aucun token si l’utilisateur est déconnecté', async () => {
    expect(await auth.getToken()).toBeUndefined();
  });

  it('ne modifie pas le profil si aucun utilisateur n’est connecté', () => {
    auth.updateName('Lina');

    expect(auth.currentUser()).toBeNull();
  });
});
