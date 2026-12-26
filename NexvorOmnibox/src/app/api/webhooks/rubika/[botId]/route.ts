import {NextResponse} from 'next/server';
import {timingSafeEqual} from 'node:crypto';
import {supabaseAdmin} from '@/lib/supabase-admin';

export const runtime='nodejs';

export async function POST(req:Request,{params}:{params:Promise<{botId:string}>}){
 try{
  const{botId}=await params;
  const supplied=new URL(req.url).searchParams.get('secret')||'';
  if(!/^[a-f0-9]{64}$/i.test(supplied))return NextResponse.json({error:'Unauthorized'},{status:401});
  const admin=supabaseAdmin();
  const{data:bot,error}=await admin.from('bot_connections').select('id,webhook_secret').eq('id',botId).eq('platform','rubika').single();
  if(error||!bot?.webhook_secret)return NextResponse.json({error:'Not found'},{status:404});
  const expected=String(bot.webhook_secret);
  const a=Buffer.from(supplied);
  const b=Buffer.from(expected);
  if(a.length!==b.length||!timingSafeEqual(a,b))return NextResponse.json({error:'Unauthorized'},{status:401});

  const body=await req.json();
  const update=body.update||body;
  const message=update.new_message||update.message;
  if(update.type&&update.type!=='NewMessage')return NextResponse.json({ok:true});
  if(!update.chat_id||!message?.message_id)return NextResponse.json({ok:true});
  const senderId=message.sender_id||'';
  const{error:insertError}=await admin.from('bot_messages').upsert({
   bot_id:bot.id,
   platform_message_id:null,
   platform_message_key:String(message.message_id),
   chat_id:String(update.chat_id),
   chat_type:null,
   sender_id:senderId?String(senderId):null,
   sender_name:senderId?String(senderId):'کاربر روبیکا',
   text_body:typeof message.text==='string'?message.text:null,
   media_type:null,
   file_id:null,
   raw_update:body
  },{onConflict:'bot_id,chat_id,platform_message_key',ignoreDuplicates:true});
  if(insertError)return NextResponse.json({error:'Storage error'},{status:500});
  return NextResponse.json({ok:true});
 }catch{return NextResponse.json({error:'Bad request'},{status:400});}
}
