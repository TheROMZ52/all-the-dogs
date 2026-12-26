import {NextResponse} from 'next/server';
import {randomBytes} from 'node:crypto';
import {supabaseAdmin} from '@/lib/supabase-admin';
import {encryptToken} from '@/lib/crypto';

export const runtime='nodejs';

export async function POST(req:Request){
 try{
  const auth=req.headers.get('authorization')||'';
  const access=auth.startsWith('Bearer ')?auth.slice(7):'';
  if(!access)return NextResponse.json({error:'ابتدا وارد حساب شو.'},{status:401});
  const admin=supabaseAdmin();
  const{data:userData,error:userError}=await admin.auth.getUser(access);
  if(userError||!userData.user)return NextResponse.json({error:'نشست معتبر نیست.'},{status:401});
  const{platform,token}=await req.json();
  if(!['telegram','rubika'].includes(platform)||typeof token!=='string'||token.length<8||token.length>512)return NextResponse.json({error:'اطلاعات اتصال معتبر نیست.'},{status:400});

  let displayName='',username='';
  if(platform==='telegram'){
   const response=await fetch('https://api.telegram.org/bot'+token+'/getMe',{cache:'no-store',signal:AbortSignal.timeout(10000)});
   const result=await response.json();
   if(!response.ok||!result.ok||!result.result?.id)return NextResponse.json({error:'توکن تلگرام معتبر نیست.'},{status:400});
   displayName=result.result.first_name||'Telegram bot';
   username=result.result.username||String(result.result.id);
  }else{
   const response=await fetch('https://botapi.rubika.ir/v3/'+token+'/getMe',{method:'POST',cache:'no-store',signal:AbortSignal.timeout(10000)});
   const result=await response.json();
   const info=result.data?.bot||result.data||result.bot||{};
   if(!response.ok||result.status!=='OK'||(!info.bot_id&&!info.id&&!info.username&&!info.name&&!info.bot_name))return NextResponse.json({error:'توکن روبیکا معتبر نیست یا پاسخ API قابل شناسایی نبود.'},{status:400});
   displayName=info.bot_title||info.bot_name||info.name||info.username||'Rubika bot';
   username=info.username||info.bot_id||info.id||displayName;
  }

  const webhookSecret=randomBytes(32).toString('hex');
  const encrypted=encryptToken(token);
  const{data,error}=await admin.from('bot_connections').insert({owner_id:userData.user.id,platform,display_name:displayName,username,...encrypted,webhook_secret:webhookSecret,status:'connected'}).select('id,platform,display_name,username,status,created_at').single();
  if(error)return NextResponse.json({error:error.code==='23505'?'این ربات قبلاً متصل شده است.':'ذخیره ربات ناموفق بود؛ جدول دیتابیس را بررسی کن.'},{status:error.code==='23505'?409:500});

  const base=(process.env.APP_BASE_URL||'').replace(/\/$/,'');
  let webhook='not_configured';
  if(base){
   const endpoint=base+'/api/webhooks/'+platform+'/'+data.id;
   const hook=platform==='telegram'
    ?await fetch('https://api.telegram.org/bot'+token+'/setWebhook',{method:'POST',headers:{'content-type':'application/json'},body:JSON.stringify({url:endpoint,secret_token:webhookSecret,allowed_updates:['message','edited_message','channel_post']}),cache:'no-store',signal:AbortSignal.timeout(15000)})
    :await fetch('https://botapi.rubika.ir/v3/'+token+'/updateBotEndpoints',{method:'POST',headers:{'content-type':'application/json'},body:JSON.stringify({url:endpoint+'?secret='+webhookSecret,type:'ReceiveUpdate'}),cache:'no-store',signal:AbortSignal.timeout(15000)});
   const hookResult=await hook.json();
   webhook=platform==='telegram'?(hookResult.ok?'active':'failed'):(hookResult.status==='OK'?'active':'failed');
   if(webhook==='failed')await admin.from('bot_connections').update({status:'error'}).eq('id',data.id);
  }
  return NextResponse.json({bot:data,webhook});
 }catch(e){
  const msg=e instanceof Error?e.message:'';
  return NextResponse.json({error:msg.includes('Encryption key')||msg.includes('Server configuration')?'تنظیمات سرور کامل نیست.':'درخواست نامعتبر یا خطای سرویس.'},{status:500});
 }
}
