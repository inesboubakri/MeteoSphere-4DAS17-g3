import { defineConfig } from 'vitest/config';

// Tous les fichiers de test tournent en même temps : sur un PC chargé ou sur GitHub, 5 secondes (par défaut) ne suffisent pas.
export default defineConfig({ test: { testTimeout: 30_000 } });
