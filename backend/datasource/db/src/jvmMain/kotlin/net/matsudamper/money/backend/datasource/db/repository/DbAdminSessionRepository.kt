package net.matsudamper.money.backend.datasource.db.repository

import java.time.Clock
import java.time.LocalDateTime
import java.util.UUID
import net.matsudamper.money.backend.app.interfaces.AdminSessionRepository
import net.matsudamper.money.backend.app.interfaces.element.AdminSession
import net.matsudamper.money.backend.app.interfaces.element.AdminSessionId
import net.matsudamper.money.backend.datasource.db.DbConnection
import net.matsudamper.money.db.schema.tables.JAdminSessions
import net.matsudamper.money.db.schema.tables.records.JAdminSessionsRecord
import org.jooq.impl.DSL

/**
 * ==  eq  左項の値が右項の値に等しいときに真になる
 * >   gt  左項の値が右項の値より大きいときに真になる
 * >=  ge  左項の値が右項の値以上のときに真になる
 * <=  le  左項の値が右項の値以下のときに真になる
 * <   lt  左項の値が右項の値より小さいときに真になる
 * !=  ne  左項の値が右項の値に等しくないときに真になる
 */
class DbAdminSessionRepository(
    private val dbConnection: DbConnection,
    private val clock: Clock,
) : AdminSessionRepository {
    private val adminSession = JAdminSessions.ADMIN_SESSIONS

    /**
     * 期限は最終使用から10分
     * @return 有効なセッション。無効または期限切れの場合はnull
     */
    override fun verifySession(adminSessionId: String): AdminSession? {
        // 期限切れのセッションを削除する
        dbConnection.use {
            DSL.using(it)
                .deleteFrom(adminSession)
                .where(
                    adminSession.EXPIRE_DATETIME
                        .lt(DSL.localDateTime(LocalDateTime.now(clock))),
                )
                .execute()
        }

        dbConnection.use {
            // セッションを検証する
            DSL.using(it)
                .select()
                .from(adminSession)
                .where(
                    adminSession.SESSION_ID.eq(adminSessionId)
                        .and(
                            adminSession.EXPIRE_DATETIME
                                .gt(DSL.localDateTime(LocalDateTime.now(clock))),
                        ),
                )
                .fetchAny()
        } ?: return null

        val sessionId = dbConnection.use {
            // 有効期限を更新する
            DSL.using(it)
                .update(adminSession)
                .set(
                    adminSession.EXPIRE_DATETIME,
                    DSL.localDateTime(
                        LocalDateTime.now(clock)
                            .plusMinutes(10),
                    ),
                )
                .where(
                    adminSession.SESSION_ID.eq(adminSessionId),
                )
                .returningResult(adminSession)
                .fetchOne()!!
                .value1()!!
        }
        return sessionId.toResponse()
    }

    override fun createSession(): AdminSession {
        val sessionId = dbConnection.use {
            DSL.using(it)
                .insertInto(adminSession)
                .set(
                    adminSession.EXPIRE_DATETIME,
                    DSL.localDateTime(LocalDateTime.now(clock).plusMinutes(10)),
                )
                .set(adminSession.SESSION_ID, UUID.randomUUID().toString())
                .returningResult(adminSession)
                .fetchOne()!!
                .value1()!!
        }

        return sessionId.toResponse()
    }

    // コネクションプールの暖機と解放は DbConnectionImpl が行う
    override fun warmup() = Unit

    override fun close() = Unit

    private fun JAdminSessionsRecord.toResponse(): AdminSession {
        return AdminSession(
            adminSessionId = AdminSessionId(sessionId!!),
            expire = expireDatetime!!,
        )
    }
}
