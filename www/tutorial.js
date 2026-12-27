(() => {
    'use strict';
    const SEEN_KEY='lmp_tutorial_seen_v3';
    const settings=document.getElementById('settingsPanel');
    const app=document.getElementById('app');

    // screen: 단계를 보여 주기 전에 준비할 화면. event: 직접 해 보면 자동으로 넘어가는 동작.
    const steps=[
        {icon:'👋',title:'LMP에 오신 걸 환영해요',text:'1분이면 충분해요. 표시된 곳을 직접 눌러 보거나 [다음]으로 넘기세요.'},
        {icon:'🔍',title:'음악 찾기',text:'곡 이름이나 폴더 이름으로 검색할 수 있어요.',target:'#search',screen:'music'},
        {icon:'📁',title:'폴더별로 보기',text:'폴더를 누르면 그 안의 음악만 모아서 보여 줘요.',target:'#folderChips',screen:'music'},
        {icon:'⭐',title:'즐겨찾기',text:'별을 누르면 즐겨찾기 탭에 모여요.',target:'.favorite-button',event:'click',screen:'music'},
        {icon:'▶️',title:'재생',text:'재생 버튼을 눌러 보세요. 화면을 꺼도 음악은 계속 나와요.',target:'#play',event:'click',screen:'music'},
        {icon:'🔀',title:'셔플과 반복',text:'왼쪽은 순서 섞기, 오른쪽은 한 곡 반복이에요.',target:'.controls',screen:'music'},
        {icon:'📺',title:'YouTube 대기열',text:'YouTube 링크를 붙여넣고 [추가]를 누르면 대기열에 쌓여요. youtu.be와 Shorts 링크도 돼요.',target:'#youtubeForm',screen:'youtube'},
        {icon:'🎨',title:'테마 바꾸기',text:'마음에 드는 색을 골라 보세요. 홈 화면 위젯에도 함께 적용돼요.',target:'#themeOptions',event:'click',screen:'settings'},
        {icon:'🧩',title:'홈 화면 위젯',text:'홈 화면을 길게 눌러 위젯에서 LMP를 찾아보세요. 4x1 컨트롤, 2x2 CD, 4x4 대기열 세 가지가 있어요.'},
        {icon:'🎉',title:'준비 끝!',text:'설정의 [사용법 튜토리얼 다시 보기]에서 언제든 다시 볼 수 있어요.'}
    ];

    const layer=document.createElement('div');
    layer.className='tutorial-layer';
    layer.hidden=true;
    layer.innerHTML=`
        <div class="tutorial-spot"></div>
        <section class="tutorial-card" role="dialog" aria-labelledby="tutorialTitle" aria-describedby="tutorialText">
            <div class="tutorial-top">
                <div class="tutorial-progress" role="progressbar" aria-label="튜토리얼 진행" aria-valuemin="1"><i></i></div>
                <span class="tutorial-count"></span>
                <button type="button" class="tutorial-skip">건너뛰기</button>
            </div>
            <div class="tutorial-body">
                <span class="tutorial-icon" aria-hidden="true"></span>
                <div aria-live="polite"><h2 id="tutorialTitle"></h2><p id="tutorialText"></p></div>
            </div>
            <div class="tutorial-actions">
                <button type="button" class="tutorial-back">이전</button>
                <button type="button" class="tutorial-next"></button>
            </div>
        </section>`;
    document.body.appendChild(layer);
    const $=selector=>layer.querySelector(selector);
    const spot=$('.tutorial-spot'), card=$('.tutorial-card'), progress=$('.tutorial-progress');

    let active=[], index=0, running=false, frame=0;

    const isVisible=element=>element.getClientRects().length>0 && getComputedStyle(element).visibility!=='hidden';
    const findTarget=()=>active[index].target ? [...document.querySelectorAll(active[index].target)].find(isVisible) || null : null;

    function prepareScreen(screen) {
        settings.classList.toggle('hidden',screen!=='settings');
        if (screen==='youtube') switchMode('youtube');
        if (screen==='music' && !['playlist','repeat','favorites'].includes(currentTab)) {
            const tab=['playlist','repeat','favorites'].find(id=>visibleTabs.includes(id));
            if (tab) switchMode(tab);
        }
    }

    // 대상이 위쪽에 있으면 카드를 아래에, 아래쪽에 있으면 위에 둔다.
    function position() {
        if (!running) return;
        const target=findTarget();
        const box=target?.getBoundingClientRect();
        const height=card.offsetHeight, gap=16, edge=12;
        layer.classList.toggle('no-target',!box);
        if (!box) {
            card.style.top=Math.max(edge,(innerHeight-height)/2)+'px';
            return;
        }
        const top=Math.max(4,box.top-6), bottom=Math.min(innerHeight-4,box.bottom+6);
        Object.assign(spot.style,{
            left:Math.max(4,box.left-6)+'px',
            top:top+'px',
            width:Math.min(innerWidth-8,box.width+12)+'px',
            height:Math.max(0,bottom-top)+'px'
        });
        const below=innerHeight-bottom>=top;
        const wanted=below ? bottom+gap : top-gap-height;
        card.style.top=Math.max(edge,Math.min(innerHeight-height-edge,wanted))+'px';
    }

    function schedulePosition() {
        cancelAnimationFrame(frame);
        frame=requestAnimationFrame(position);
    }

    function render() {
        const step=active[index], last=index===active.length-1;
        prepareScreen(step.screen);
        $('.tutorial-icon').textContent=step.icon;
        $('#tutorialTitle').textContent=step.title;
        $('#tutorialText').textContent=step.text;
        $('.tutorial-count').textContent=`${index+1} / ${active.length}`;
        $('.tutorial-progress i').style.width=`${(index+1)/active.length*100}%`;
        progress.setAttribute('aria-valuemax',active.length);
        progress.setAttribute('aria-valuenow',index+1);
        $('.tutorial-skip').hidden=last;
        $('.tutorial-back').hidden=index===0;
        $('.tutorial-next').textContent=last ? '시작하기' : '다음';
        findTarget()?.scrollIntoView({block:step.screen==='settings' ? 'start' : 'nearest'});
        position();
        $('.tutorial-next').focus({preventScroll:true});
    }

    function go(offset) {
        index=Math.max(0,Math.min(active.length-1,index+offset));
        render();
    }

    function finish() {
        running=false;
        layer.hidden=true;
        settings.classList.add('hidden');
        try { localStorage.setItem(SEEN_KEY,'1'); } catch (_) {}
    }

    function start() {
        if (running) return;
        const hasMusicTab=visibleTabs.some(id=>['playlist','repeat','favorites'].includes(id));
        active=steps.filter(step=>
            (step.screen!=='youtube' || visibleTabs.includes('youtube')) && (step.screen!=='music' || hasMusicTab));
        index=0;
        running=true;
        layer.hidden=false;
        render();
    }

    $('.tutorial-next').onclick=()=>index===active.length-1 ? finish() : go(1);
    $('.tutorial-back').onclick=()=>go(-1);
    $('.tutorial-skip').onclick=finish;

    document.addEventListener('click',event=>{
        if (!running || active[index].event!=='click') return;
        const target=findTarget(), step=index;
        if (target && target!==event.target && !target.contains(event.target)) return;
        // 누른 결과가 잠깐 보인 뒤 넘어간다.
        if (target) setTimeout(()=>{ if (running && index===step) go(1); },600);
    },true);
    document.addEventListener('keydown',event=>{ if (running && event.key==='Escape') finish(); });
    document.getElementById('replayTutorial').addEventListener('click',start);
    window.addEventListener('resize',schedulePosition);
    document.addEventListener('scroll',schedulePosition,true);
    new MutationObserver(()=>{ if (running) schedulePosition(); })
        .observe(app,{attributes:true,childList:true,subtree:true,attributeFilter:['class']});

    // 폴더 선택을 마치고 플레이어가 처음 열릴 때 시작한다.
    function maybeStart() {
        if (app.classList.contains('hidden')) return;
        try { if (localStorage.getItem(SEEN_KEY)==='1') return; } catch (_) {}
        start();
    }
    new MutationObserver(maybeStart).observe(app,{attributes:true,attributeFilter:['class']});
    maybeStart();
})();
