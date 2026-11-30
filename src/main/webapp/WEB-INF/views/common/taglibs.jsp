<%@ page pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fn" uri="jakarta.tags.functions" %>
<%@ taglib prefix="fmt" uri="jakarta.tags.fmt" %>
<c:set var="ctx" value="${pageContext.request.contextPath}"/>
<c:set var="dayFullKo" value="${ {'MONDAY':'월요일','TUESDAY':'화요일','WEDNESDAY':'수요일','THURSDAY':'목요일','FRIDAY':'금요일','SATURDAY':'토요일','SUNDAY':'일요일'} }"/>
<c:set var="dayKo" value="${ {'MONDAY':'월','TUESDAY':'화','WEDNESDAY':'수','THURSDAY':'목','FRIDAY':'금','SATURDAY':'토','SUNDAY':'일'} }"/>
<c:set var="ansKo" value="${ {'MORNING':'아침형','NIGHT':'밤형','TOGETHER':'함께','INDEPENDENT':'독립','PLANNED':'계획형','FLEXIBLE':'유연형','FREQUENT':'자주','OCCASIONAL':'가끔','HIGH':'높음','LOW':'낮음','OFFLINE':'대면','ONLINE':'비대면','HYBRID':'혼합형'} }"/>
<c:set var="catKo" value="${ {'CERTIFICATION':'자격증','JOB_PREPARATION':'취업 준비','COMPETITION':'대회 준비','MAJOR_STUDY':'전공 공부','LANGUAGE':'어학','PUBLIC_SERVICE_EXAM':'공무원 시험','ENTRANCE_EXAM':'입시','READING':'독서','OTHER':'기타'} }"/>
<c:set var="regionKo" value="${ {'SEOUL':'서울','BUSAN':'부산','DAEGU':'대구','INCHEON':'인천','GWANGJU':'광주','DAEJEON':'대전','ULSAN':'울산','SEJONG':'세종','GYEONGGI':'경기','GANGWON':'강원','CHUNGBUK':'충북','CHUNGNAM':'충남','JEONBUK':'전북','JEONNAM':'전남','GYEONGBUK':'경북','GYEONGNAM':'경남','JEJU':'제주','ONLINE':'온라인'} }"/>
<c:set var="schStatusKo" value="${ {'SCHEDULED':'예정','IN_PROGRESS':'진행 중','ENDED':'종료'} }"/>
<c:set var="schTypeKo" value="${ {'REGULAR':'정기','AD_HOC':'수시','SELF_STUDY':'자습','ETC':'기타'} }"/>
<c:set var="attKo" value="${ {'PRESENT':'출석','LATE':'지각','ABSENT':'결석'} }"/>
<c:set var="appStatusKo" value="${ {'PENDING':'대기 중','APPROVED':'승인','REJECTED':'거절'} }"/>
<c:set var="timeKo" value="${ {'M':'아침형','N':'밤형'} }"/>
<c:set var="methodKo" value="${ {'T':'함께','A':'독립'} }"/>
<c:set var="planningKo" value="${ {'P':'계획형','F':'유연형'} }"/>
<c:set var="levelKo" value="${ {'L':'낮음','M':'보통','H':'높음'} }"/>
<c:set var="communicationKo" value="${ {'L':'가끔','M':'보통','H':'자주'} }"/>
<c:set var="modeKo" value="${ {'O':'대면','X':'비대면'} }"/>
<c:set var="typeImg" value="${ {'000':'profile_000_wolf.svg','001':'profile_001_panda.svg','010':'profile_010_owl.svg','011':'profile_011_cat.svg','100':'profile_100_squirrel.svg','101':'profile_101_beaver.svg','110':'profile_110_otter.svg','111':'profile_111_rabbit.svg'} }"/>
<c:set var="goalScopeKo" value="${ {'TEAM':'팀 목표','PERSONAL':'개인 목표'} }"/>
<c:set var="critKo" value="${ {'STUDY_TIME':'선호 학습 시간','STUDY_METHOD':'학습 방식','PLANNING_STYLE':'계획 성향','COMMUNICATION_STYLE':'소통 빈도','STUDY_INTENSITY':'학습 강도','ACTIVITY_MODE':'활동 방식','ACTIVITY_METRICS':'팀 활동 지표','ACTIVITY':'팀 활동 지표'} }"/>
