'use client';
import {FormEvent,useState} from 'react';
import {supabaseBrowser} from '@/lib/supabase-browser';
export default function Login(){const[email,setEmail]=useState(''),[busy,setBusy]=useState(false),[message,setMessage]=useState('');
async function submit(e:FormEvent){e.preventDefault();setBusy(true);setMessage('');const{error}=await supabaseBrowser.auth.signInWithOtp({email,options:{emailRedirectTo:window.location.origin}});setBusy(false);setMessage(error?'ارسال لینک ورود ناموفق بود. تنظیمات ایمیل سوپابیس را بررسی کن.':'لینک ورود به ایمیلت ارسال شد.');}
return <main className="loginWrap"><form className="loginCard" onSubmit={submit}><div className="logo">N</div><small>NEXVOR OMNIBOX</small><h1>ورود به فضای کاری</h1><p>برای مدیریت ربات‌ها، لینک ورود یک‌بارمصرف دریافت کن.</p><label htmlFor="email">ایمیل</label><input id="email" type="email" required value={email} onChange={e=>setEmail(e.target.value)} placeholder="name@example.com"/><button className="submit" disabled={busy}>{busy?'در حال ارسال...':'ارسال لینک ورود'}</button>{message&&<p role="status">{message}</p>}</form></main>}
