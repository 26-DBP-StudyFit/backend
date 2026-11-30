<%@ page contentType="text/html;charset=UTF-8" language="java" pageEncoding="UTF-8" %>
<%@ include file="/WEB-INF/views/common/taglibs.jsp" %>
<c:set var="retake" value="${mode eq 'retake'}"/>
<jsp:include page="/WEB-INF/views/common/header.jsp">
  <jsp:param name="title" value="스터디 타입 검사"/>
  <jsp:param name="nav" value="none"/>
  <jsp:param name="sub" value="${retake ? '재검사' : '회원가입 2 / 2 · 스터디 타입 검사'}"/>
</jsp:include>

<form method="post" id="surveyForm" class="col" style="gap:24px">

  <section class="card" style="gap:16px">
    <div class="row between">
      <div class="col" style="gap:4px">
        <h1>스터디 타입 검사</h1>
        <div class="sub-text">6가지 질문에 답하면 나의 Study Type을 알려드려요. 가장 가까운 것 하나씩 골라주세요.</div>
      </div>
      <div style="font-size:15px">답변 <b id="cnt" style="color:var(--primary)">0 / 6</b></div>
    </div>
    <div class="bar"><i id="barFill" style="width:0"></i></div>
  </section>

  <div class="grid2">
    <section class="card q" style="gap:12px">
      <div class="row" style="gap:8px"><span class="q-no">1</span><span class="sub-text">선호 학습 시간</span></div>
      <h2>주로 언제 공부할 때 집중이 잘 되나요?</h2>
      <label class="choice"><input type="radio" name="studyTime" value="M" ${studyProfile.studyTime eq 'M' ? 'checked' : ''}><span class="box"><span class="radio"></span><span><b>아침형</b><small>오전에 집중이 잘 돼요</small></span></span></label>
      <label class="choice"><input type="radio" name="studyTime" value="N" ${studyProfile.studyTime eq 'N' ? 'checked' : ''}><span class="box"><span class="radio"></span><span><b>밤형</b><small>늦은 시간에 집중이 잘 돼요</small></span></span></label>
    </section>

    <section class="card q" style="gap:12px">
      <div class="row" style="gap:8px"><span class="q-no">2</span><span class="sub-text">학습 방식</span></div>
      <h2>어떤 방식으로 공부하는 게 더 잘 맞나요?</h2>
      <label class="choice"><input type="radio" name="studyMethod" value="T" ${studyProfile.studyMethod eq 'T' ? 'checked' : ''}><span class="box"><span class="radio"></span><span><b>함께</b><small>같은 시간에 모여 함께 공부해요</small></span></span></label>
      <label class="choice"><input type="radio" name="studyMethod" value="A" ${studyProfile.studyMethod eq 'A' ? 'checked' : ''}><span class="box"><span class="radio"></span><span><b>독립</b><small>각자 공부하고 필요할 때 공유해요</small></span></span></label>
    </section>

    <section class="card q" style="gap:12px">
      <div class="row" style="gap:8px"><span class="q-no">3</span><span class="sub-text">계획 성향</span></div>
      <h2>공부 계획은 어떻게 세우는 편인가요?</h2>
      <label class="choice"><input type="radio" name="planningStyle" value="P" ${studyProfile.planningStyle eq 'P' ? 'checked' : ''}><span class="box"><span class="radio"></span><span><b>계획형</b><small>일정과 분량을 미리 정해요</small></span></span></label>
      <label class="choice"><input type="radio" name="planningStyle" value="F" ${studyProfile.planningStyle eq 'F' ? 'checked' : ''}><span class="box"><span class="radio"></span><span><b>유연형</b><small>상황에 맞춰 유연하게 조절해요</small></span></span></label>
    </section>

    <section class="card q" style="gap:12px">
      <div class="row" style="gap:8px"><span class="q-no">4</span><span class="sub-text">소통 빈도</span></div>
      <h2>팀원들과 얼마나 자주 소통하고 싶나요?</h2>
      <label class="choice"><input type="radio" name="communicationStyle" value="H" ${studyProfile.communicationStyle eq 'H' ? 'checked' : ''}><span class="box"><span class="radio"></span><span><b>자주</b><small>자주 대화하고 활발하게 공유해요</small></span></span></label>
      <label class="choice"><input type="radio" name="communicationStyle" value="L" ${studyProfile.communicationStyle eq 'L' ? 'checked' : ''}><span class="box"><span class="radio"></span><span><b>가끔</b><small>필요할 때 가끔 연락해요</small></span></span></label>
    </section>

    <section class="card q" style="gap:12px">
      <div class="row" style="gap:8px"><span class="q-no">5</span><span class="sub-text">학습 강도</span></div>
      <h2>어느 정도 강도로 공부하고 싶나요?</h2>
      <label class="choice"><input type="radio" name="studyIntensity" value="H" ${studyProfile.studyIntensity eq 'H' ? 'checked' : ''}><span class="box"><span class="radio"></span><span><b>높음</b><small>몰입해서 높은 강도로 진행해요</small></span></span></label>
      <label class="choice"><input type="radio" name="studyIntensity" value="L" ${studyProfile.studyIntensity eq 'L' ? 'checked' : ''}><span class="box"><span class="radio"></span><span><b>낮음</b><small>부담 없이 여유롭게 진행해요</small></span></span></label>
    </section>

    <section class="card q" style="gap:12px">
      <div class="row" style="gap:8px"><span class="q-no">6</span><span class="sub-text">활동 방식</span></div>
      <h2>스터디는 어떤 방식으로 하고 싶나요?</h2>
      <label class="choice"><input type="radio" name="activityMode" value="O" ${studyProfile.activityMode eq 'O' ? 'checked' : ''}><span class="box"><span class="radio"></span><span><b>대면</b><small>직접 만나서 함께 공부해요</small></span></span></label>
      <label class="choice"><input type="radio" name="activityMode" value="X" ${studyProfile.activityMode eq 'X' ? 'checked' : ''}><span class="box"><span class="radio"></span><span><b>비대면</b><small>온라인으로 편하게 공부해요</small></span></span></label>
    </section>
  </div>

  <div class="row between">
    <a class="btn outline" href="${ctx}${retake ? '/mypage' : '/user/join'}">이전</a>
    <div class="row">
      <span class="sub-text" id="hint">아직 답하지 않은 질문이 6개 있어요</span>
      <button type="submit" class="btn" id="submitBtn">결과 보기</button>
    </div>
  </div>
</form>

<script>
  (function () {
    var cards = document.querySelectorAll('.q');
    var names = ['studyTime', 'studyMethod', 'planningStyle', 'communicationStyle', 'studyIntensity', 'activityMode'];
    var form = document.getElementById('surveyForm');
    function update() {
      var n = 0;
      cards.forEach(function (c, i) {
        var done = form.querySelector('input[name=' + names[i] + ']:checked') !== null;
        c.querySelector('.q-no').classList.toggle('done', done);
        if (done) n++;
      });
      document.getElementById('cnt').textContent = n + ' / 6';
      document.getElementById('barFill').style.width = Math.round(n * 100 / 6) + '%';
      document.getElementById('hint').textContent = n === 6 ? '모든 질문에 답했어요' : '아직 답하지 않은 질문이 ' + (6 - n) + '개 있어요';
    }
    form.addEventListener('change', update);
    form.addEventListener('submit', function (e) {
      for (var i = 0; i < names.length; i++) {
        if (!form.querySelector('input[name=' + names[i] + ']:checked')) {
          e.preventDefault();
          cards[i].scrollIntoView({ behavior: 'smooth', block: 'center' });
          document.getElementById('hint').textContent = (i + 1) + '번 질문에 답해주세요';
          return;
        }
      }
    });
    update();
  })();
</script>

<jsp:include page="/WEB-INF/views/common/footer.jsp"/>
