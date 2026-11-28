'use strict';
/* RFC-0018: the bulk manager. Served by a clock; all signing in and sending happens here, in the browser. */
(function () {
  var crypto=window.ReteCrypto,$=function(id){return document.getElementById(id);},clocks=[],running=false;
  function say(text,bad){var m=$('message');m.textContent=text;m.className=bad?'error':'';}

  /* The list is plain INI text: [manager] holds the ID, every other section is one clock. */
  function parse(text){var out={user:'',clocks:[]},section=null,lines=text.split(/\r?\n/);
    for(var i=0;i<lines.length;i++){var line=lines[i].trim();if(!line||line[0]==='#'||line[0]===';')continue;
      var head=/^\[(.+)\]$/.exec(line);if(head){var name=head[1].trim();section=name.toLowerCase()==='manager'?'manager':{name:name,address:'',selected:true,line:i};if(section!=='manager')out.clocks.push(section);continue;}
      var eq=line.indexOf('=');if(eq<1)throw new Error('Line '+(i+1)+' is neither a [section] nor key = value: '+line);
      var key=line.slice(0,eq).trim().toLowerCase(),value=line.slice(eq+1).trim();
      if(section==='manager'){if(key==='id')out.user=value;}
      else if(section){if(key==='address')section.address=value;else if(key==='selected')section.selected=!/^(no|false|0|off)$/i.test(value);}
      else throw new Error('Line '+(i+1)+' comes before any [section]');}
    return out;}
  /* "http://192.0.2.21:8080/manager" and "192.0.2.21" both become the authority the clock checks. */
  function authority(address){var a=address.trim().replace(/^http:\/\//i,'');if(/^https:/i.test(a))throw new Error('Use http://, not https://');a=a.split('/')[0];
    if(!/^\d{1,3}(\.\d{1,3}){3}(:\d{1,5})?$/.test(a))throw new Error('Not a numeric IPv4 address such as 192.0.2.21:8080: '+address);
    if(!/:\d{1,5}$/.test(a))a+=':8080';return a;}
  /* A tick rewrites only that clock's own "selected" line, so remarks and order are kept. */
  function setSelected(clock,on){var lines=$('list').value.split('\n'),end=lines.length;
    for(var i=clock.line+1;i<lines.length;i++)if(/^\s*\[/.test(lines[i])){end=i;break;}
    var done=false;for(i=clock.line+1;i<end;i++)if(/^\s*selected\s*=/i.test(lines[i])){lines[i]='selected = '+(on?'yes':'no');done=true;break;}
    if(!done){var at=end;while(at>clock.line+1&&!lines[at-1].trim())at--;lines.splice(at,0,'selected = '+(on?'yes':'no'));}$('list').value=lines.join('\n');clock.selected=on;}
  function read(){var list=parse($('list').value);clocks=list.clocks;if(list.user&&!$('user').value)$('user').value=list.user;render();return list;}
  function render(){var body=$('clocks').tBodies[0];body.textContent='';clocks.forEach(function(c){var tr=document.createElement('tr'),box=document.createElement('input');box.type='checkbox';box.checked=c.selected;box.setAttribute('aria-label','Send to '+c.name);
      box.onchange=function(){setSelected(c,box.checked);read();};
      var cells=[box,c.name,c.address,c.result||''];cells.forEach(function(v){var td=document.createElement('td');if(typeof v==='string')td.textContent=v;else td.appendChild(v);tr.appendChild(td);});c.cell=tr.lastChild;body.appendChild(tr);});}
  function result(c,text,bad){c.result=text;if(c.cell){c.cell.textContent=text;c.cell.className=bad?'error':'';}}

  async function post(base,path,values){var r=await fetch('http://'+base+path,{method:'POST',headers:{'Content-Type':'application/x-www-form-urlencoded'},body:new URLSearchParams(values).toString(),credentials:'omit',redirect:'error'});if(!r.ok)throw new Error(r.status+': '+await r.text());return r.json();}
  /* The same proofs the clock's own page makes, with the clock's authority in place of location.host. */
  async function signIn(base,user,password){var c=await post(base,'/auth/challenge',{user:user}),nonce=crypto.base64(crypto.random(24)),key=await crypto.derive(password,crypto.unbase64(c.salt),c.iterations);
    try{var transcript=base+'\n'+c.id+'\n'+c.nonce+'\n'+nonce,proof=crypto.base64(await crypto.hmac(key,'reteclock-login-v1\n'+transcript));var r=await post(base,'/auth/login',{id:c.id,nonce:nonce,proof:proof});
      return {base:base,id:r.id,key:await crypto.hmac(key,'reteclock-session-v1\n'+transcript),counter:0};}finally{key.fill(0);}}
  async function signed(s,method,path,headers,body){headers=headers||{};var counter=++s.counter,type=headers['Content-Type']||'',csrf=headers['X-CSRF-Token']||'',revision=headers['X-Settings-Revision']||'';
    var size=body==null?0:body instanceof Blob?body.size:new TextEncoder().encode(body).length,hash=crypto.hex(await crypto.digest(body==null?'':body));
    var common=[s.id,String(counter),method,path,s.base,type,csrf,revision];
    var h=new Headers(headers);h.set('X-Auth-Session',s.id);h.set('X-Auth-Counter',String(counter));
    h.set('X-Auth-Head',crypto.base64(await crypto.hmac(s.key,['reteclock-head-v1'].concat(common,[String(size)]).join('\n'))));
    h.set('X-Auth-Proof',crypto.base64(await crypto.hmac(s.key,['reteclock-request-v1'].concat(common,[hash]).join('\n'))));
    var r=await fetch('http://'+s.base+path,{method:method,headers:h,body:body==null?undefined:body,credentials:'omit',redirect:'error'}),text=await r.text();if(!r.ok)throw new Error(r.status+': '+text);return text;}
  /* Signed out at once: a clock keeps at most eight sessions. */
  async function signOut(s){try{if(!s.csrf)s.csrf=JSON.parse(await signed(s,'GET','/state')).csrf;await signed(s,'POST','/auth/logout',{'Content-Type':'application/x-www-form-urlencoded','X-CSRF-Token':s.csrf},'');}catch(e){}finally{s.key.fill(0);}}
  function reason(e){return e instanceof TypeError?'No answer. Is its web administration running, the bulk manager switch on, and the address right?':e.message;}

  /* One clock after another: a clock's sign-in limit is never spent by retries, and errors stay with their clock. */
  async function run(upload){if(running)return;var list;try{list=read();}catch(e){say(e.message,true);return;}
    var picked=clocks.filter(function(c){return c.selected;}),user=$('user').value.trim(),password=$('password').value,file=$('file').files[0];
    if(!picked.length){say('Tick at least one clock.',true);return;}
    try{if(!user)throw new Error('Enter the administrator ID.');crypto.checkPassword(password);if(upload&&!file)throw new Error('Choose a settings file.');if(file&&file.size>64*1024*1024)throw new Error('Maximum upload: 64 MiB');}catch(e){say(e.message,true);return;}
    running=true;$('check').disabled=$('upload').disabled=true;var good=0;
    try{for(var i=0;i<picked.length;i++){var c=picked[i],s=null;result(c,'Working…');
        try{var base=authority(c.address);s=await signIn(base,user,password);var state=JSON.parse(await signed(s,'GET','/state'));s.csrf=state.csrf;
          if(upload){var q=new URLSearchParams({kind:'settings',name:file.name,mode:'apply'});
            /* 409: the clock's settings moved between reading and sending (a clock that has just started
               writes its own). Read again and send again, twice at most; this is not a sign-in, so no limit is spent. */
            for(var tries=0;;tries++){try{result(c,await signed(s,'POST','/upload?'+q,{'Content-Type':'application/octet-stream','X-CSRF-Token':state.csrf,'X-Settings-Revision':String(state.revision)},file));break;}
              catch(e){if(tries>=2||!/^409:/.test(e.message))throw e;await new Promise(function(ok){setTimeout(ok,1000);});state=JSON.parse(await signed(s,'GET','/state'));}}}
          else result(c,'Signed in. '+(state.status||''));good++;}
        catch(e){result(c,reason(e),true);}
        finally{if(s)await signOut(s);}}}
    finally{password='';$('password').value='';running=false;$('check').disabled=$('upload').disabled=false;}
    say(good+' of '+picked.length+' clocks '+(upload?'updated':'answered')+'. The password has been cleared.',good<picked.length);}

  $('read').onclick=function(){try{read();say(clocks.length+' clocks in the list.');}catch(e){say(e.message,true);}};
  $('add-here').onclick=function(){var t=$('list').value.replace(/\s*$/,'');$('list').value=(t?t+'\n\n':'[manager]\nid = '+$('user').value.trim()+'\n\n')+'[This clock]\naddress = '+location.host+'\nselected = yes\n';try{read();}catch(e){say(e.message,true);}};
  /* Read again after each tick: a tick may add a line and move the sections below it. */
  function tickAll(on){try{read();for(var k=0;k<clocks.length;k++){setSelected(clocks[k],on);read();}}catch(e){say(e.message,true);}}
  $('all').onclick=function(){tickAll(true);};
  $('none').onclick=function(){tickAll(false);};
  $('user').onchange=function(){var lines=$('list').value.split('\n'),m=-1,end=lines.length,i;for(i=0;i<lines.length;i++){if(/^\s*\[manager\]\s*$/i.test(lines[i]))m=i;else if(m>=0&&/^\s*\[/.test(lines[i])){end=i;break;}}
    var v='id = '+$('user').value.trim();if(m<0){lines.unshift('[manager]',v,'');}else{var done=false;for(i=m+1;i<end;i++)if(/^\s*id\s*=/i.test(lines[i])){lines[i]=v;done=true;}if(!done)lines.splice(m+1,0,v);}
    $('list').value=lines.join('\n');try{read();}catch(e){}};
  $('check').onclick=function(){run(false);};
  $('send').onsubmit=function(e){e.preventDefault();run(true);};
  $('list').value='# ReteClock bulk manager: keep this text, paste it back next time.\n[manager]\nid = \n\n[This clock]\naddress = '+location.host+'\nselected = yes\n';read();
})();
