<%@ page contentType="text/html;charset=UTF-8" language="java" pageEncoding="UTF-8" %>
<%@ include file="/WEB-INF/views/common/taglibs.jsp" %>
<jsp:include page="/WEB-INF/views/common/header.jsp">
  <jsp:param name="title" value="팀 생성"/>
  <jsp:param name="size" value="narrow"/>
</jsp:include>

<h1>팀 생성</h1>

<form class="form-card" method="post" action="${ctx}/teams" id="teamForm">
  <div class="field">
    <label for="title">팀 제목</label>
    <input id="title" name="title" type="text" placeholder="팀 제목을 입력해주세요." required>
  </div>

  <div class="form-grid">
    <div class="field">
      <label for="cat">팀 카테고리</label>
      <select id="cat" name="studyCategory" required>
        <c:forEach var="o" items="${fn:split('CERTIFICATION:자격증,JOB_PREPARATION:취업 준비,COMPETITION:대회 준비,MAJOR_STUDY:전공 공부,LANGUAGE:어학,PUBLIC_SERVICE_EXAM:공무원 시험,ENTRANCE_EXAM:입시,READING:독서,OTHER:기타', ',')}">
          <option value="${fn:substringBefore(o, ':')}">${fn:substringAfter(o, ':')}</option>
        </c:forEach>
      </select>
    </div>
    <div class="field">
      <label for="max">모집 인원</label>
      <input id="max" name="recruitCount" type="number" min="2" placeholder="예: 5" required>
    </div>
  </div>

  <div class="form-grid">
    <div class="field">
      <label for="region">활동 지역</label>
      <select id="region" name="regionCode" required>
        <c:forEach var="o" items="${fn:split('SEOUL:서울특별시,BUSAN:부산광역시,DAEGU:대구광역시,INCHEON:인천광역시,GWANGJU:광주광역시,DAEJEON:대전광역시,ULSAN:울산광역시,SEJONG:세종특별자치시,GYEONGGI:경기도,GANGWON:강원특별자치도,CHUNGBUK:충청북도,CHUNGNAM:충청남도,JEONBUK:전북특별자치도,JEONNAM:전라남도,GYEONGBUK:경상북도,GYEONGNAM:경상남도,JEJU:제주특별자치도,ONLINE:온라인', ',')}">
          <option value="${fn:substringBefore(o, ':')}">${fn:substringAfter(o, ':')}</option>
        </c:forEach>
      </select>
    </div>
    <div class="field">
      <label for="temp">필요한 온도 (가입 가능한 지원자 온도)</label>
      <input id="temp" name="temperature" type="number" step="0.1" placeholder="예: 36.5">
    </div>
  </div>

  <div class="form-grid">
    <fieldset>
      <legend>선호 요일</legend>
      <div class="check-group">
        <c:forEach var="o" items="${fn:split('SUNDAY:일,MONDAY:월,TUESDAY:화,WEDNESDAY:수,THURSDAY:목,FRIDAY:금,SATURDAY:토', ',')}">
          <label class="check"><input type="radio" name="studyDay" value="${fn:substringBefore(o, ':')}" required>${fn:substringAfter(o, ':')}</label>
        </c:forEach>
      </div>
    </fieldset>
    <fieldset>
      <legend>선호 시간대</legend>
      <div class="row" style="gap:8px;flex-wrap:nowrap">
        <label for="t1" class="sr-only">시작 시간</label>
        <select id="t1" name="preferredStartTime">
          <c:forEach var="h" begin="9" end="21" step="2">
            <option value="${h < 10 ? '0' : ''}${h}:00">${h < 10 ? '0' : ''}${h}:00</option>
          </c:forEach>
        </select>
        <span>~</span>
        <label for="t2" class="sr-only">끝 시간</label>
        <select id="t2" name="preferredEndTime">
          <c:forEach var="h" begin="11" end="23" step="2">
            <option value="${h}:00">${h}:00</option>
          </c:forEach>
        </select>
      </div>
    </fieldset>
  </div>

  <div class="field">
    <label for="intro">모집 소개글</label>
    <textarea id="intro" name="description" placeholder="마음을 사로잡을 소개글을 적어주세요."></textarea>
  </div>

  <div class="btn-row end">
    <a class="btn outline" href="${ctx}/main">닫기</a>
    <button type="submit" class="btn">등록</button>
  </div>
</form>

<script>
  (function () {
    var f = document.getElementById('teamForm');
    f.addEventListener('submit', function (e) {
      if (f.preferredStartTime.value >= f.preferredEndTime.value) {
        e.preventDefault();
        alert('끝 시간이 시작 시간보다 늦어야 해요.');
      }
    });
  })();
</script>

<jsp:include page="/WEB-INF/views/common/footer.jsp"/>
