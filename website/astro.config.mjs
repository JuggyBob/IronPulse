import { defineConfig } from 'astro/config';
import react from '@astrojs/react';

export default defineConfig({
  site: 'https://juggybob.github.io',
  base: process.env.BASE_PATH || '/IronPulse',
  integrations: [react()],
});
