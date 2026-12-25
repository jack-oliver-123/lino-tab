import { marked } from 'marked';
import sanitizeHtml from 'sanitize-html';
export type Category={id:string;name:string;description:string;icon:string};
export type Article={id:string;slug:string;title:string;excerpt:string;category_id:string;tags:string;cover:string;body:string;status:string;published_at?:string;created_at:string;updated_at:string;version:number};
export type Entry={id:string;kind:string;name:string;description:string;body:string;tags:string;link:string;label:string;icon:string;visible:boolean;sort_order:number};
export async function api<T>(path:string):Promise<T>{
 const base=process.env.API_BASE||'http://localhost:8080';
 const res=await fetch(base+'/api'+path,{signal:AbortSignal.timeout(7000)});
 if(!res.ok)throw Object.assign(new Error('内容服务暂不可用'),{status:res.status});
 return res.json();
}
export function formatDate(input?:string){return input?new Intl.DateTimeFormat('zh-CN',{timeZone:'Asia/Shanghai',year:'numeric',month:'2-digit',day:'2-digit'}).format(new Date(input)).replaceAll('/','-'):''}
export function readingTime(text:string){return Math.max(1,Math.ceil((text||'').length/350))}
export function renderMarkdown(raw:string){return sanitizeHtml(marked.parse(raw||'',{async:false}) as string,{
 allowedTags:sanitizeHtml.defaults.allowedTags.concat(['img','h1','h2','h3','h4','del','details','summary','hr']),
 allowedAttributes:{a:['href','title'],img:['src','alt','title','loading'],code:['class'],th:['align'],td:['align']},
 allowedSchemes:['http','https','mailto'],allowedSchemesByTag:{img:['http','https']},allowProtocolRelative:false,
 transformTags:{img:(tag,attribs)=>({tagName:tag,attribs:{...attribs,loading:'lazy'}})}
 })}
export const nav=[['/','首页'],['/articles','文章'],['/knowledge','知识库'],['/projects','项目'],['/resources','资源'],['/products','产品'],['/about','关于']];
export const sections:Record<string,{label:string,title:string,desc:string}>={knowledge:{label:'Knowledge',title:'学习知识库',desc:'把零散的笔记连成系统化的知识地图。'},projects:{label:'Build in public',title:'项目展示',desc:'从灵感到作品，记录每一次构建与探索。'},resources:{label:'Toolkit',title:'资源导航',desc:'整理值得反复使用的开发文档、工具与学习资源。'},products:{label:'Products',title:'产品中心',desc:'让学习与实践产生可复用的数字资产。'}};
