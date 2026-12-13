using Microsoft.AspNetCore.Authorization;
using Microsoft.AspNetCore.Mvc;
using Roomify.API.DTOs.Payments;
using Roomify.API.Helpers;
using Roomify.API.Services.Interfaces;

namespace Roomify.API.Controllers;

[ApiController]
[Route("api/student/payments")]
[Authorize]
public class StudentPaymentsController : ControllerBase
{
    private readonly IPaymentService _paymentService;

    public StudentPaymentsController(
        IPaymentService paymentService)
    {
        _paymentService = paymentService;
    }

    // ============================================================
    // GET LIST
    // GET /api/student/payments
    // GET /api/student/payments?status=PENDING
    // GET /api/student/payments?paymentType=RENT
    // ============================================================

    [Authorize(Roles = "STUDENT")]
    [HttpGet]
    public async Task<ActionResult<PaymentListResponse>> GetPayments(
        [FromQuery] string? status = null,
        [FromQuery] string? paymentType = null,
        [FromQuery] int page = 1,
        [FromQuery] int pageSize = 10)
    {
        var userId = User.GetRequiredUserId();

        var result =
            await _paymentService.GetStudentPaymentsAsync(
                userId,
                status,
                paymentType,
                page,
                pageSize);

        return Ok(result);
    }

    // ============================================================
    // GET DETAIL
    // GET /api/student/payments/{paymentId}
    // ============================================================

    [Authorize(Roles = "STUDENT")]
    [HttpGet("{paymentId:long}")]
    public async Task<ActionResult<PaymentResponse>> GetPaymentById(
        long paymentId)
    {
        var userId = User.GetRequiredUserId();

        var result =
            await _paymentService.GetStudentPaymentByIdAsync(
                userId,
                paymentId);

        return Ok(result);
    }

    // ============================================================
    // SUBMIT PAYMENT INFORMATION
    // PATCH /api/student/payments/{paymentId}/submit
    // ============================================================

    [Authorize(Roles = "STUDENT")]
    [HttpPatch("{paymentId:long}/submit")]
    public async Task<ActionResult<PaymentResponse>> SubmitPayment(
        long paymentId,
        [FromBody] SubmitPaymentRequest request)
    {
        var userId = User.GetRequiredUserId();

        var result =
            await _paymentService.SubmitAsync(
                userId,
                paymentId,
                request);

        return Ok(result);
    }

    // ============================================================
    // CANCEL
    // PATCH /api/student/payments/{paymentId}/cancel
    // ============================================================

    [Authorize(Roles = "STUDENT")]
    [HttpPatch("{paymentId:long}/cancel")]
    public async Task<ActionResult<PaymentResponse>> CancelPayment(
        long paymentId)
    {
        var userId = User.GetRequiredUserId();

        var result =
            await _paymentService.CancelByStudentAsync(
                userId,
                paymentId);

        return Ok(result);
    }
    // Gửi thông tin và ảnh trong cùng request; không cần endpoint upload tạm.
    [Authorize(Roles = "STUDENT")]
    [HttpPost("{paymentId:long}/submit-evidence")]
    [Consumes("multipart/form-data")]
    [RequestSizeLimit(6 * 1024 * 1024)]
    public async Task<IActionResult> SubmitEvidence(long paymentId,
        [FromForm] SubmitPaymentRequest request, IFormFile? file, CancellationToken cancellationToken)
    {
        return Ok(await _paymentService.SubmitEvidenceAsync(User.GetRequiredUserId(), paymentId,
            request, file, cancellationToken));
    }

    [Authorize(Roles = "STUDENT,LANDLORD,ADMIN")]
    [HttpGet("/api/payments/{paymentId:long}/evidence/{fileName}")]
    [ResponseCache(NoStore = true, Location = ResponseCacheLocation.None)]
    public async Task<IActionResult> GetEvidence(long paymentId, string fileName, CancellationToken cancellationToken)
    {
        var result = await _paymentService.GetEvidenceAsync(User.GetRequiredUserId(), User.IsInRole("ADMIN"),
            paymentId, fileName, cancellationToken);
        Response.Headers["X-Content-Type-Options"] = "nosniff";
        return File(result.Bytes, result.ContentType);
    }
}
