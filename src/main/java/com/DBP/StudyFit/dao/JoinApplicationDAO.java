package com.DBP.StudyFit.dao;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import com.DBP.StudyFit.domain.JoinApplication;
import com.DBP.StudyFit.JDBCUtil;
import com.DBP.StudyFit.domain.JoinApplicationStatus;
import com.DBP.StudyFit.domain.StudyType;
import com.DBP.StudyFit.dto.ApplicationDetailDTO;
import com.DBP.StudyFit.dto.ApplicationListDTO;
import org.springframework.stereotype.Repository;

@Repository
public class JoinApplicationDAO {


    // 새로운 팀 가입 신청 등록
    public int create(JoinApplication application) {
        JDBCUtil jdbcUtil = new JDBCUtil();
        int newId = -1;

        try {
            String query = "SELECT seq_join_application.NEXTVAL FROM dual";
            jdbcUtil.setSqlAndParameters(query, null);

            ResultSet rs = jdbcUtil.executeQuery();
            if (rs.next())
                newId = rs.getInt(1);

            StringBuffer insert = new StringBuffer();
            insert.append("INSERT INTO join_application ");
            insert.append("(application_id, team_id, member_id, ");
            insert.append("status, created_at, processed_at) ");
            insert.append("VALUES (?, ?, ?, 'P', SYSDATE, NULL)");

            jdbcUtil.setSqlAndParameters(
                    insert.toString(),
                    new Object[] {
                            newId,
                            application.getTeamId(),
                            application.getUserId()
                    }
            );

            jdbcUtil.executeUpdate();
            jdbcUtil.commit();

            application.setApplicationId(newId);
            application.setStatus(JoinApplicationStatus.PENDING);
            return newId;

        } catch (Exception ex) {
            jdbcUtil.rollback();
            ex.printStackTrace();
        } finally {
            jdbcUtil.close();
        }

        return -1;
    }

    // 신청 번호로 가입 신청 조회
    public JoinApplication findApplicationById(int applicationId) {
        JDBCUtil jdbcUtil = new JDBCUtil();

        StringBuffer query = new StringBuffer();
        query.append("SELECT application_id, team_id, member_id, ");
        query.append("status, created_at, processed_at ");
        query.append("FROM join_application ");
        query.append("WHERE application_id = ?");

        jdbcUtil.setSqlAndParameters(
                query.toString(),
                new Object[] {applicationId}
        );

        try {
            ResultSet rs = jdbcUtil.executeQuery();

            if (rs.next())
                return map(rs);

        } catch (Exception ex) {
            ex.printStackTrace();
        } finally {
            jdbcUtil.close();
        }

        return null;
    }

    public Optional<JoinApplication> findPendingCandidateApplication(int teamId, int candidateId) {
        String sql = """
                SELECT application_id, team_id, member_id, status, created_at, processed_at
                FROM join_application
                WHERE team_id = ? AND member_id = ? AND status = ?
                ORDER BY created_at DESC NULLS LAST, application_id DESC
                """;

        try (Connection connection = new JDBCUtil().getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setInt(1, teamId);
            statement.setInt(2, candidateId);
            statement.setString(3, JoinApplicationStatus.PENDING.getCode());
            statement.setMaxRows(1);

            try (ResultSet result = statement.executeQuery()) {
                return result.next() ? Optional.of(map(result)) : Optional.empty();
            }
        } catch (SQLException e) {
            throw new IllegalStateException("후보의 가입 신청 조회 중 오류가 발생했습니다.", e);
        }
    }

    // 특정 팀에 들어온 가입 신청 목록 조회
    public List<JoinApplication> findApplicationsByTeamId(int teamId) {
        JDBCUtil jdbcUtil = new JDBCUtil();

        StringBuffer query = new StringBuffer();
        query.append("SELECT application_id, team_id, member_id, ");
        query.append("status, created_at, processed_at ");
        query.append("FROM join_application ");
        query.append("WHERE team_id = ? ");
        query.append("ORDER BY created_at DESC");

        jdbcUtil.setSqlAndParameters(
                query.toString(),
                new Object[] {teamId}
        );

        try {
            ResultSet rs = jdbcUtil.executeQuery();

            List<JoinApplication> applicationList =
                    new ArrayList<JoinApplication>();

            while (rs.next())
                applicationList.add(map(rs));

            return applicationList;

        } catch (Exception ex) {
            ex.printStackTrace();
        } finally {
            jdbcUtil.close();
        }

        return null;
    }

    // 특정 회원이 보낸 가입 신청 목록 조회
    public List<JoinApplication> findApplicationsByApplicantId(
            int applicantId) {
        JDBCUtil jdbcUtil = new JDBCUtil();


        StringBuffer query = new StringBuffer();
        query.append("SELECT application_id, team_id, member_id, ");
        query.append("status, created_at, processed_at ");
        query.append("FROM join_application ");
        query.append("WHERE member_id = ? ");
        query.append("ORDER BY created_at DESC");

        jdbcUtil.setSqlAndParameters(
                query.toString(),
                new Object[] {applicantId}
        );

        try {
            ResultSet rs = jdbcUtil.executeQuery();

            List<JoinApplication> applicationList =
                    new ArrayList<JoinApplication>();

            while (rs.next())
                applicationList.add(map(rs));

            return applicationList;

        } catch (Exception ex) {
            ex.printStackTrace();
        } finally {
            jdbcUtil.close();
        }

        return null;
    }

    // 동일한 팀에 처리 대기 중인 신청이 있는지 확인
    public boolean existingPendingApplication(
            int teamId, int userId) {
        JDBCUtil jdbcUtil = new JDBCUtil();

        String query =
                "SELECT COUNT(*) FROM join_application "
                        + "WHERE team_id = ? "
                        + "AND member_id = ? "
                        + "AND status = 'P'";

        jdbcUtil.setSqlAndParameters(
                query,
                new Object[] {teamId, userId}
        );

        try {
            ResultSet rs = jdbcUtil.executeQuery();

            if (rs.next())
                return rs.getInt(1) > 0;

        } catch (Exception ex) {
            ex.printStackTrace();
        } finally {
            jdbcUtil.close();
        }

        return false;
    }

    // 신청 상태 변경: A(승인), R(거절)
    public int updateStatus(int applicationId, String status) {
        JDBCUtil jdbcUtil = new JDBCUtil();

        String update =
                "UPDATE join_application "
                        + "SET status = ?, processed_at = SYSDATE "
                        + "WHERE application_id = ? "
                        + "AND status = 'P'";

        jdbcUtil.setSqlAndParameters(
                update,
                new Object[] {status, applicationId}
        );

        try {
            int result = jdbcUtil.executeUpdate();
            jdbcUtil.commit();

            return result;

        } catch (Exception ex) {
            jdbcUtil.rollback();
            ex.printStackTrace();
        } finally {
            jdbcUtil.close();
        }

        return 0;
    }

    public int updateStatus(Connection conn, int applicationId, String status)
            throws SQLException {
        String update = "UPDATE join_application "
                + "SET status = ?, processed_at = SYSDATE "
                + "WHERE application_id = ? AND status = 'P'";
        try (PreparedStatement ps = conn.prepareStatement(update)) {
            ps.setString(1, status);
            ps.setInt(2, applicationId);
            return ps.executeUpdate();
        }
    }

    // 회원 탈퇴 시 그 회원의 처리 전(P) 신청을 모두 거절(R)로 변경 (트랜잭션용, 바뀐 행 수 반환)
    public int rejectPendingByMember(Connection conn, int memberId) throws SQLException {
        String update = "UPDATE join_application "
                + "SET status = 'R', processed_at = SYSDATE "
                + "WHERE member_id = ? AND status = 'P'";
        try (PreparedStatement ps = conn.prepareStatement(update)) {
            ps.setInt(1, memberId);
            return ps.executeUpdate();
        }
    }

    // 신청자가 처리 전 신청을 취소
    public int remove(int applicationId, int applicantId) {
        JDBCUtil jdbcUtil = new JDBCUtil();

        String delete =
                "DELETE FROM join_application "
                        + "WHERE application_id = ? "
                        + "AND member_id = ? "
                        + "AND status = 'P'";

        jdbcUtil.setSqlAndParameters(
                delete,
                new Object[] {applicationId, applicantId}
        );

        try {
            int result = jdbcUtil.executeUpdate();
            jdbcUtil.commit();

            return result;

        } catch (Exception ex) {
            jdbcUtil.rollback();
            ex.printStackTrace();
        } finally {
            jdbcUtil.close();
        }

        return 0;
    }

    // 조회 결과를 JoinApplication 객체로 변환
    private JoinApplication map(ResultSet rs) throws SQLException {
        JoinApplication application = new JoinApplication();

        application.setApplicationId(
                rs.getInt("application_id")
        );
        application.setTeamId(
                rs.getInt("team_id")
        );
        application.setUserId(
                rs.getInt("member_id")
        );
        String statusStr = rs.getString("status");
        if (statusStr != null) {
            application.setStatus(JoinApplicationStatus.fromCode(statusStr));
        }
        Timestamp createdTs = rs.getTimestamp("created_at");
        if (createdTs != null) {
            application.setCreatedAt(createdTs.toLocalDateTime());
        }

        Timestamp processedTs = rs.getTimestamp("processed_at");
        if (processedTs != null) {
            application.setProcessedAt(processedTs.toLocalDateTime());
        }

        return application;
    }

    // 팀의 대기 중 신청 목록 조회
    // 신청 번호, 팀 번호, 신청자 회원 번호, 신청자 이름, 학습 유형, 신청 일시를 담아서 반환
    public List<ApplicationListDTO> findPendingApplicationsWithApplicant(int teamId) {
        JDBCUtil jdbcUtil = new JDBCUtil();

        StringBuffer query = new StringBuffer();
        query.append("SELECT ja.application_id, ja.team_id, ja.member_id, ja.created_at, ");
        query.append("       m.member_name, sp.type_code ");
        query.append("FROM join_application ja ");
        query.append("JOIN member m ON ja.member_id = m.member_id ");
        query.append("LEFT JOIN study_profile sp ON ja.member_id = sp.member_id ");
        query.append("WHERE ja.team_id = ? AND ja.status = 'P' ");
        query.append("ORDER BY ja.created_at DESC");

        jdbcUtil.setSqlAndParameters(query.toString(), new Object[] {teamId});

        try {
            ResultSet rs = jdbcUtil.executeQuery();
            List<ApplicationListDTO> list = new ArrayList<>();
            while (rs.next()) {
                ApplicationListDTO item = new ApplicationListDTO();
                item.setApplicationId(rs.getInt("application_id"));
                item.setTeamId(rs.getInt("team_id"));
                item.setUserId(rs.getInt("member_id"));
                item.setMemberName(rs.getString("member_name"));

                StudyType type = StudyType.fromCode(rs.getString("type_code"));
                item.setStudyTypeName(type != null ? type.getTypeName() : null);

                Timestamp created = rs.getTimestamp("created_at");
                if (created != null) item.setCreatedAt(created.toLocalDateTime());
                list.add(item);
            }
            return list;
        } catch (Exception ex) {
            ex.printStackTrace();
        } finally {
            jdbcUtil.close();
        }
        return null;
    }

    // 특정 회원이 보낸 가입 신청 목록 조회 -> DTO 반환
    // 승인, 거절, 대기 전부 자신이 신청한 것만 확인 가능
    public List<ApplicationDetailDTO> findMyApplicationsWithTeam(int applicantId) {
        JDBCUtil jdbcUtil = new JDBCUtil();

        StringBuffer query = new StringBuffer();
        query.append("SELECT ja.application_id, ja.team_id, ja.member_id, ");
        query.append("ja.status, ja.created_at, ja.processed_at, t.title ");
        query.append("FROM join_application ja ");
        query.append("JOIN team t ON ja.team_id = t.team_id ");
        query.append("WHERE ja.member_id = ? ");
        query.append("ORDER BY ja.created_at DESC");

        jdbcUtil.setSqlAndParameters(query.toString(), new Object[] {applicantId});

        try {
            ResultSet rs = jdbcUtil.executeQuery();
            List<ApplicationDetailDTO> list = new ArrayList<>();

            while (rs.next()) {
                ApplicationDetailDTO dto = new ApplicationDetailDTO();
                dto.setApplicationId(rs.getInt("application_id"));
                dto.setTeamId(rs.getInt("team_id"));
                dto.setUserId(rs.getInt("member_id"));
                dto.setTeamTitle(rs.getString("title"));
                dto.setStatus(JoinApplicationStatus.fromCode(rs.getString("status")));

                Timestamp createdTs = rs.getTimestamp("created_at");
                if (createdTs != null) dto.setCreatedAt(createdTs.toLocalDateTime());
                Timestamp processedTs = rs.getTimestamp("processed_at");
                if (processedTs != null) dto.setProcessedAt(processedTs.toLocalDateTime());

                list.add(dto);
            }
            return list;
        } catch (Exception ex) {
            ex.printStackTrace();
        } finally {
            jdbcUtil.close();
        }
        return null;   // DB 오류 시 null
    }
}
