import {NextResponse} from 'next/server';
import {supabaseAdmin} from '@/lib/supabase-admin';
import {decryptToken} from '@/lib/crypto';

export const runtime='nodejs';
export const dynamic='force-dynamic';

export async function GET(req:Request){
 try{
  const header=req.headers.get('authorization')||'';
  const access=header.startsWith('Bearer ')?header.slice(7):'';
  const url=new URL(req.url);
  const botId=url.searchParams.get('botId')||'';
  const fileId=url.searchParams.get('fileId')||'';
  if(!access||!botId||!fileId||fileId.length>512)return NextResponse.json({error:'درخواست نامعتبر است.'},{status:400});
  const admin=supabaseAdmin();
  const{data:user,error:userError}=await admin.auth.getUser(access);
  if(userError||!user.user)return NextResponse.json({error:'نشست معتبر نیست.'},{status:401});
  const{data:bot,error}=await admin.from('bot_connections').select('id,platform,encrypted_token,token_nonce,token_tag').eq('id',botId).eq('owner_id',user.user.id).single();
  if(error||!bot)return NextResponse.json({error:'ربات پیدا نشد.'},{status:404});
  if(bot.platform!=='telegram')return NextResponse.json({error:'این پیام‌رسان پشتیبانی نمی‌شود.'},{status:501});
  const{data:message}=await admin.from('bot_messages').select('id').eq('bot_id',botId).eq('file_id',fileId).limit(1).maybeSingle();
  if(!message)return NextResponse.json({error:'فایل متعلق به این ربات نیست.'},{status:404});
  const token=decryptToken(bot.encrypted_token,bot.token_nonce,bot.token_tag);
  const api=await fetch('https://api.telegram.org/bot'+token+'/getFile?file_id='+encodeURIComponent(fileId),{cache:'no-store',signal:AbortSignal.timeout(15000)});
  const metadata=await api.json();
  if(!api.ok||!metadata.ok||!metadata.result?.file_path)return NextResponse.json({error:'فایل در تلگرام پیدا نشد.'},{status:502});
  if(typeof metadata.result.file_size==='number'&&metadata.result.file_size>20*1024*1024)return NextResponse.json({error:'حجم فایل از سقف ۲۰ مگابایت بیشتر است.'},{status:413});
  const fileResponse=await fetch('https://api.telegram.org/file/bot'+token+'/'+metadata.result.file_path,{cache:'no-store',signal:AbortSignal.timeout(30000)});
  if(!fileResponse.ok||!fileResponse.body)return NextResponse.json({error:'دریافت فایل از تلگرام ناموفق بود.'},{status:502});
  const filename=metadata.result.file_path.split('/').pop()?.replace(/[^a-zA-Z0-9._-]/g,'_')||'telegram-file';
  const mime=fileResponse.headers.get('content-type')||'application/octet-stream';
  const inlineTypes=['image/jpeg','image/png','image/webp','video/mp4','audio/mpeg','audio/ogg','audio/mp4'];
  const inline= url.searchParams.get('inline')==='1'&&inlineTypes.includes(mime.split(';')[0].trim().toLowerCase());
  return new Response(fileResponse.body,{headers:{'content-type':mime,'content-disposition':(inline?'inline':'attachment')+'; filename="'+filename+'"','cache-control':'private, no-store','x-content-type-options':'nosniff'}});
 }catch{return NextResponse.json({error:'خطای سرور هنگام دریافت فایل.'},{status:500});}
}
