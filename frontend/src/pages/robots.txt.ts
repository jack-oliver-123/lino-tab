import type {APIRoute} from 'astro';
export const GET:APIRoute=({url})=>new Response('User-agent: *\nDisallow: /admin\nDisallow: /api/admin\nSitemap: '+new URL('/sitemap.xml',process.env.SITE_URL||url.origin).href+'\n',{headers:{'Content-Type':'text/plain'}});
