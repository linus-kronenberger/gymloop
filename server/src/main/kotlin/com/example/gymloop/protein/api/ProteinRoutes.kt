package com.example.gymloop.protein.api

import com.example.gymloop.protein.application.DeleteProteinEntryUseCase
import com.example.gymloop.protein.application.GetDailyProteinLogUseCase
import com.example.gymloop.protein.application.LogProteinEntryUseCase
import com.example.gymloop.protein.application.SetProteinGoalUseCase
import com.example.gymloop.protein.domain.DomainResult
import com.example.gymloop.protein.domain.EpochMillis
import com.example.gymloop.protein.domain.ProteinDomainError
import com.example.gymloop.protein.domain.ProteinEntryId
import com.example.gymloop.protein.domain.ProteinRepository
import com.example.gymloop.protein.domain.TrackingDate
import io.ktor.http.HttpStatusCode
import io.ktor.server.request.receive
import io.ktor.server.response.respond
import io.ktor.server.routing.Route
import io.ktor.server.routing.delete
import io.ktor.server.routing.get
import io.ktor.server.routing.post
import io.ktor.server.routing.put
import io.ktor.server.routing.route
import java.time.LocalDate
import java.util.UUID

fun Route.proteinRoutes(
    repository: ProteinRepository,
    clockMillis: () -> Long = { System.currentTimeMillis() },
    todayIsoDate: () -> String = { LocalDate.now().toString() },
) {
    val getDailyLog = GetDailyProteinLogUseCase(repository)
    val setGoal = SetProteinGoalUseCase(repository)
    val logEntry = LogProteinEntryUseCase(repository)
    val deleteEntry = DeleteProteinEntryUseCase(repository)

    route("/api/v1/protein") {
        get("/goal") {
            val goal = repository.getGoal()
            if (goal == null) {
                call.respond(
                    HttpStatusCode.NotFound,
                    ApiErrorResponse(
                        code = "GOAL_NOT_SET",
                        message = "Es wurde noch kein tägliches Proteinziel festgelegt.",
                    ),
                )
            } else {
                call.respond(HttpStatusCode.OK, goal.toDto())
            }
        }

        put("/goal") {
            val request = call.receive<SetProteinGoalRequest>()
            when (val result = setGoal(request.dailyTargetGrams, EpochMillis(clockMillis()))) {
                is DomainResult.Success -> call.respond(HttpStatusCode.OK, result.value.toDto())
                is DomainResult.Failure -> call.respond(
                    result.error.toHttpStatus(),
                    result.error.toApiError(),
                )
            }
        }

        get("/daily") {
            val rawDate = call.request.queryParameters["date"] ?: todayIsoDate()
            when (val result = getDailyLog.byIsoDate(rawDate)) {
                is DomainResult.Success -> call.respond(HttpStatusCode.OK, result.value.toDto())
                is DomainResult.Failure -> call.respond(
                    result.error.toHttpStatus(),
                    result.error.toApiError(),
                )
            }
        }

        post("/entries") {
            val request = call.receive<CreateProteinEntryRequest>()
            val entryId = ProteinEntryId(UUID.randomUUID().toString())
            val result = logEntry(
                entryId = entryId,
                rawDate = request.date,
                amountGrams = request.amountGrams,
                rawLabel = request.label,
                recordedAt = EpochMillis(clockMillis()),
            )
            when (result) {
                is DomainResult.Success -> call.respond(HttpStatusCode.Created, result.value.toDto())
                is DomainResult.Failure -> call.respond(
                    result.error.toHttpStatus(),
                    result.error.toApiError(),
                )
            }
        }

        delete("/entries/{id}") {
            val rawId = call.parameters["id"].orEmpty()
            if (rawId.isBlank()) {
                call.respond(
                    HttpStatusCode.BadRequest,
                    ApiErrorResponse(code = "INVALID_ID", message = "Eintrags-ID fehlt."),
                )
                return@delete
            }
            val rawDate = call.request.queryParameters["date"] ?: todayIsoDate()
            if (!TrackingDate.isValidIsoDate(rawDate)) {
                val error = ProteinDomainError.InvalidTrackingDate(rawDate)
                call.respond(error.toHttpStatus(), error.toApiError())
                return@delete
            }

            when (val result = deleteEntry(TrackingDate(rawDate), ProteinEntryId(rawId))) {
                is DomainResult.Success -> call.respond(HttpStatusCode.OK, result.value.toDto())
                is DomainResult.Failure -> call.respond(
                    result.error.toHttpStatus(),
                    result.error.toApiError(),
                )
            }
        }
    }
}

private fun ProteinDomainError.toHttpStatus(): HttpStatusCode = when (this) {
    is ProteinDomainError.InvalidProteinAmount,
    is ProteinDomainError.InvalidMealLabel,
    is ProteinDomainError.InvalidTrackingDate,
    -> HttpStatusCode.BadRequest
    is ProteinDomainError.EntryNotFound -> HttpStatusCode.NotFound
    is ProteinDomainError.DuplicateEntryId -> HttpStatusCode.Conflict
}

private fun ProteinDomainError.toApiError(): ApiErrorResponse = when (this) {
    is ProteinDomainError.InvalidProteinAmount -> ApiErrorResponse("INVALID_PROTEIN_AMOUNT", message)
    is ProteinDomainError.InvalidMealLabel -> ApiErrorResponse("INVALID_MEAL_LABEL", message)
    is ProteinDomainError.InvalidTrackingDate -> ApiErrorResponse("INVALID_TRACKING_DATE", message)
    is ProteinDomainError.EntryNotFound -> ApiErrorResponse("ENTRY_NOT_FOUND", message)
    is ProteinDomainError.DuplicateEntryId -> ApiErrorResponse("DUPLICATE_ENTRY_ID", message)
}
