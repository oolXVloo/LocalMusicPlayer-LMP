(() => {
    'use strict';
    const key='lmp_tutorial_seen_v2';
    const steps=[
        {title:'음악 찾기',text:'검색창을 눌러 곡이나 폴더 이름을 입력해 보세요.',target:'#search',event:'focusin'},
        {title:'파일 트리',text:'폴더를 선택하면 하위 폴더가 위쪽에 표시됩니다. 폴더를 눌러 해당 음악만 볼 수 있어요. 폴더가 없다면 폴더 변경에서 선택하세요.',target:'#folderChips .chip, #folderChips button',fallback:'#changeFolders',optional:true},
        {title:'즐겨찾기',text:'곡 옆의 별 버튼을 눌러 즐겨찾기에 추가해 보세요.',target:'.favorite-button',optional:true},
        {title:'재생',text:'실제 재생 버튼을 눌러 음악을 재생하거나 일시정지해 보세요.',target:'#play',event:'click',optional:true},
        {title:'셔플과 반복',text:'셔플 버튼으로 순서를 섞고 반복 버튼으로 한 곡을 반복할 수 있어요.',target:'#shuffle',event:'click',optional:true},
        {title:'설정 열기',text:'톱니바퀴 버튼을 눌러 설정을 열어 보세요.',target:'#openSettings',event:'click'},
        {title:'테마 바꾸기',text:'마음에 드는 테마를 직접 선택해 보세요. 사용자 지정에서 배경색, 글자색, 강조색도 바꿀 수 있습니다.',target:'#themeOptions .theme-option',event:'click',settings:true,optional:true},
        {title:'설정 닫기',text:'닫기 버튼을 눌러 음악 화면으로 돌아가세요.',target:'#closeSettings',event:'click',settings:true},
        {title:'안내 완료',text:'설정에서 언제든 사용법 튜토리얼을 다시 볼 수 있습니다.'}
    ];
    const layer=document.createElement('div');
    layer.className='tutorial-layer';layer.hidden=true;
    layer.innerHTML='<div class="tutorial-spot" hidden></div><section class="tutorial-caption" aria-label="사용 안내"><small></small><h2></h2><p></p><div class="tutorial-actions"></div></section>';
    document.body.appendChild(layer);
    const spot=layer.querySelector('.tutorial-spot'), caption=layer.querySelector('section'), actions=layer.querySelector('.tutorial-actions');
    let index=0,running=false,target=null,listener=null;
    const visible=el=>el && el.getClientRects().length && getComputedStyle(el).visibility!=='hidden';
    function find(){
        const s=steps[index];
        if(!s.target)return null;
        return [...document.querySelectorAll(s.target)].find(visible) || (s.fallback && [...document.querySelectorAll(s.fallback)].find(visible)) || null;
    }
    function position(){
        if(!running)return;
        target=find();
        const r=target && target.getBoundingClientRect();
        spot.hidden=!r || r.bottom<0 || r.top>innerHeight;
        caption.classList.toggle('top',!!r && r.top>innerHeight*.48);
        if(!spot.hidden)Object.assign(spot.style,{left:Math.max(1,r.left-3)+'px',top:Math.max(1,r.top-3)+'px',width:r.width+6+'px',height:r.height+6+'px'});
    }
    function finish(){running=false;layer.hidden=true;try{localStorage.setItem(key,'1');}catch(_){}}
    function next(){if(index===steps.length-1)finish();else{index++;render();}}
    function button(label,fn){const b=document.createElement('button');b.type='button';b.textContent=label;b.onclick=fn;actions.appendChild(b);}
    function render(){
        const s=steps[index];
        caption.querySelector('small').textContent=(index+1)+' / '+steps.length;
        caption.querySelector('h2').textContent=s.title;caption.querySelector('p').textContent=s.text;
        actions.replaceChildren();
        if(index>0)button('이전',()=>{
            if(steps[index].settings && !steps[index-1].settings && index!==5) document.getElementById('closeSettings').click();
            index--;render();
        });
        button(index===steps.length-1?'완료':'건너뛰기',index===steps.length-1?finish:next);
        if(!s.event)button('다음',next);
        position();
        if(s.settings && target && (target.getBoundingClientRect().top<0 || target.getBoundingClientRect().bottom>innerHeight)) target.scrollIntoView({block:'center'});
    }
    function start(){if(running)return;index=0;running=true;layer.hidden=false;render();}
    function handle(e){
        if(!running)return;
        const s=steps[index], el=find();
        if(s.event===e.type && el && (el===e.target || el.contains(e.target))) {
            const current=index;
            setTimeout(()=>{if(running && index===current)next();},0);
        }
    }
    document.addEventListener('click',handle,true);document.addEventListener('focusin',handle,true);
    document.getElementById('replayTutorial').addEventListener('click',()=>{document.getElementById('closeSettings').click();start();});
    window.addEventListener('resize',position);document.addEventListener('scroll',position,true);
    new MutationObserver(()=>{if(running)position();}).observe(document.getElementById('app'),{attributes:true,subtree:true,attributeFilter:['class']});
    function maybeStart(){try{if(localStorage.getItem(key)==='1')return;}catch(_){} if(!document.getElementById('app').classList.contains('hidden'))start();}
    new MutationObserver(maybeStart).observe(document.getElementById('app'),{attributes:true,attributeFilter:['class']});
    maybeStart();
})();
