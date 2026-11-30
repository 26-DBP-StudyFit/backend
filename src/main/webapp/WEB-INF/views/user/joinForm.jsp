<%@ page contentType="text/html;charset=UTF-8" language="java" pageEncoding="UTF-8" %>
<%@ include file="/WEB-INF/views/common/taglibs.jsp" %>
<jsp:include page="/WEB-INF/views/common/header.jsp">
  <jsp:param name="title" value="회원가입"/>
  <jsp:param name="nav" value="none"/>
  <jsp:param name="size" value="center"/>
</jsp:include>

<form class="form-card auth" style="max-width:520px" method="post" action="${ctx}/user/join" id="joinForm">
  <div class="col" style="gap:4px">
    <h1 style="font-size:28px">회원가입</h1>
    <div class="sub-text" style="font-size:15px">가입 후 스터디 타입 검사를 진행해요.</div>
  </div>

  <div class="col" style="gap:16px">
    <div class="field">
      <label for="email">이메일<span class="req"> *</span></label>
      <input id="email" name="email" type="email" placeholder="이메일 주소" value="<c:out value='${param.email}'/>" required>
      <div class="hint">로그인 아이디로 사용돼요. 이미 가입된 이메일은 쓸 수 없어요.</div>
    </div>
    <div class="field">
      <label for="name">이름<span class="req"> *</span></label>
      <input id="name" name="name" type="text" placeholder="이름" value="<c:out value='${param.name}'/>" required>
    </div>
    <div class="field">
      <label for="pw">비밀번호<span class="req"> *</span></label>
      <input id="pw" name="password" type="password" placeholder="비밀번호" required>
    </div>
    <div class="field">
      <label for="pw2">비밀번호 확인<span class="req"> *</span></label>
      <input id="pw2" name="passwordConfirm" type="password" placeholder="비밀번호 확인" required>
      <div class="hint" id="pwMsg">비밀번호와 같은지만 확인해요.</div>
    </div>
    <div class="field">
      <label for="studentId">학번<span class="req"> *</span></label>
      <input id="studentId" name="studentId" type="text" placeholder="학번" value="<c:out value='${param.studentId}'/>" required>
      <div class="hint">이미 가입된 학번은 쓸 수 없어요.</div>
    </div>
    <div class="field">
      <label for="gender">성별<span class="opt"> (선택)</span></label>
      <select id="gender" name="gender">
        <option value="">선택 안 함</option>
        <option value="M" ${param.gender eq 'M' ? 'selected' : ''}>남성 (M)</option>
        <option value="F" ${param.gender eq 'F' ? 'selected' : ''}>여성 (F)</option>
      </select>
    </div>
    <div class="field">
      <label for="major">전공<span class="opt"> (선택)</span></label>
      <input id="major" name="major" type="text" placeholder="전공" value="<c:out value='${param.major}'/>">
    </div>
  </div>

  <button type="submit" class="btn block">가입하고 스터디 타입 검사하기</button>
  <div class="row" style="justify-content:center;gap:8px;font-size:14px">
    <span class="sub-text">이미 계정이 있나요?</span>
    <a class="link" href="${ctx}/user/login" style="font-weight:700">로그인</a>
  </div>
</form>

<script>
  (function () {
    var f = document.getElementById('joinForm');
    f.addEventListener('submit', function (e) {
      if (f.password.value !== document.getElementById('pw2').value) {
        e.preventDefault();
        document.getElementById('pwMsg').textContent = '비밀번호가 서로 달라요. 다시 확인해주세요.';
        document.getElementById('pw2').focus();
      }
    });
  })();
</script>

<jsp:include page="/WEB-INF/views/common/footer.jsp"/>
