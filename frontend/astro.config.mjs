import { defineConfig } from 'astro/config';
import node from '@astrojs/node';
import vue from '@astrojs/vue';
export default defineConfig({output:'server',adapter:node({mode:'standalone'}),integrations:[vue()],vite:{server:{proxy:{'/api':{target:process.env.API_BASE||'http://127.0.0.1:8080',changeOrigin:true}}}}});
