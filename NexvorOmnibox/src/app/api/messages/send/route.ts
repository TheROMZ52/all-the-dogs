import {NextResponse} from 'next/server';
import {supabaseAdmin} from '@/lib/supabase-admin';
import {decryptToken} from '@/lib/crypto';

export const runtime='nodejs';
const MAX_FILE_SIZE=20*1024*1024;
const ALLOWED_TYPES=new Set(['image/jpeg','image/png','image/webp','video/mp4','audio/mpeg','audio/ogg','audio/mp4','application/pdf','text/plain']);

export async function POST(req:Request){
 try{
  const header=req.headers.get('authorization')||'';
  const access=header.startsWith('Bearer ')?header.slice(7):'';
  if(!access)return NextResponse.json({error:'ابتدا وارد حساب شو.'},{status:401});
  const admin=supabaseAdmin();
  const{data:user,error:userError}=await admin.auth.getUser(access);
  if(userError||!user.user)return NextResponse.json({error:'نشست معتبر نیست.'},{status:401});

  const contentType=req.headers.get('content-type')||'';
  let botId='',chatId='',messageText='',file:File|null=null;
  if(contentType.includes('multipart/form-data')){
   const form=await req.formData();
   botId=String(form.get('botId')||'');chatId=String(form.get('chatId')||'');
   messageText=String(form.get('text')||'');
   const candidate=form.get('file');
   if(candidate instanceof File&&candidate.size>0)file=candidate;
  }else{
   const body=await req.json();
   botId=body.botId;chatId=body.chatId;messageText=body.text||'';
  }
  if(typeof botId!=='string'||typeof chatId!=='string'||!botId||!chatId||(!messageText.trim()&&!file)||messageText.length>1024)
   return NextResponse.json({error:'متن یا مقصد پیام معتبر نیست.'},{status:400});
  if(file&&(!ALLOWED_TYPES.has(file.type)||file.size>MAX_FILE_SIZE))
   return NextResponse.json({error:'نوع فایل پشتیبانی نمی‌شود یا حجم آن بیشتر از ۲۰ مگابایت است.'},{status:400});

  const{data:bot,error}=await admin.from('bot_connections').select('id,platform,encrypted_token,token_nonce,token_tag').eq('id',botId).eq('owner_id',user.user.id).single();
  if(error||!bot)return NextResponse.json({error:'ربات پیدا نشد.'},{status:404});
  const token=decryptToken(bot.encrypted_token,bot.token_nonce,bot.token_tag);
  if(bot.platform==='rubika'){
   if(file)return NextResponse.json({error:'ارسال فایل روبیکا هنوز در حال پیاده‌سازی است؛ فعلاً پیام متنی بفرست.'},{status:501});
   const response=await fetch('https://botapi.rubika.ir/v3/'+token+'/sendMessage',{method:'POST',headers:{'content-type':'application/json'},body:JSON.stringify({chat_id:chatId,text:messageText.trim()}),cache:'no-store',signal:AbortSignal.timeout(15000)});
   const result=await response.json();
   if(!response.ok||result.status!=='OK')return NextResponse.json({error:'ارسال پیام در روبیکا انجام نشد؛ دسترسی ربات به گفتگو را بررسی کن.'},{status:502});
   return NextResponse.json({ok:true,messageId:result.data?.message_id||null});
  }
  if(bot.platform!=='telegram')return NextResponse.json({error:'این پیام‌رسان پشتیبانی نمی‌شود.'},{status:501});
  const method=!file?'sendMessage':file.type.startsWith('image/')?'sendPhoto':file.type.startsWith('video/')?'sendVideo':file.type==='audio/ogg'?'sendVoice':file.type.startsWith('audio/')?'sendAudio':'sendDocument';
  let response:Response;
  if(file){
   const form=new FormData();form.set('chat_id',chatId);form.set(method==='sendPhoto'?'photo':method==='sendVideo'?'video':method==='sendAudio'?'audio':method==='sendVoice'?'voice':'document',file,file.name);
   if(messageText.trim())form.set('caption',messageText.trim());
   response=await fetch('https://api.telegram.org/bot'+token+'/'+method,{method:'POST',body:form,cache:'no-store',signal:AbortSignal.timeout(30000)});
  }else{
   response=await fetch('https://api.telegram.org/bot'+token+'/sendMessage',{method:'POST',headers:{'content-type':'application/json'},body:JSON.stringify({chat_id:chatId,text:messageText.trim()}),cache:'no-store',signal:AbortSignal.timeout(15000)});
  }
  const result=await response.json();
  if(!response.ok||!result.ok)return NextResponse.json({error:'ارسال انجام نشد؛ دسترسی ربات به این گفتگو یا محدودیت فایل را بررسی کن.'},{status:502});
  return NextResponse.json({ok:true,messageId:result.result?.message_id});
 }catch{return NextResponse.json({error:'خطای سرور هنگام ارسال پیام.'},{status:500});}
}