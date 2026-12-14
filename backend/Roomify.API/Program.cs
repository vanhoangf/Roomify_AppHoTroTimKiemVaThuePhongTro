using Microsoft.AspNetCore.Authentication.JwtBearer;
using Microsoft.AspNetCore.Identity;
using Microsoft.AspNetCore.Mvc;
using Microsoft.EntityFrameworkCore;
using Microsoft.IdentityModel.Tokens;
using Roomify.API.Data;
using Roomify.API.DTOs.Common;
using Roomify.API.Entities;
using Roomify.API.Middleware;
using Roomify.API.Options;
using Roomify.API.Services.Implementations;
using Roomify.API.Services.Interfaces;
using System.Text;
using System.Text.Json.Serialization;
using CloudinaryDotNet;
using Microsoft.Extensions.Options;
using Microsoft.OpenApi;

var builder = WebApplication.CreateBuilder(args);

//CONTROLLERS + VALIDATION

builder.Services
    .AddControllers().AddJsonOptions(options =>
    {
        options.JsonSerializerOptions.UnmappedMemberHandling =
            JsonUnmappedMemberHandling.Disallow;
    })
    .ConfigureApiBehaviorOptions(options =>
    {
        options.InvalidModelStateResponseFactory = context =>
        {
            var errors = context.ModelState
                .Where(x => x.Value?.Errors.Count > 0)
                .ToDictionary(
                    x => x.Key,
                    x => x.Value!.Errors
                        .Select(e =>
                            string.IsNullOrWhiteSpace(e.ErrorMessage)
                                ? "Giá trị không hợp lệ."
                                : e.ErrorMessage)
                        .ToArray()
                );

            var response = new ApiErrorResponse
            {
                StatusCode = StatusCodes.Status400BadRequest,
                ErrorCode = "VALIDATION_ERROR",
                Message = "Dữ liệu đầu vào không hợp lệ.",
                Errors = errors,
                TraceId = context.HttpContext.TraceIdentifier,
                Timestamp = DateTime.UtcNow
            };

            return new BadRequestObjectResult(response);
        };
    });

//OPENAPI

builder.Services.AddOpenApi();

builder.Services.AddEndpointsApiExplorer();
builder.Services.AddSwaggerGen(options =>
{
    options.AddSecurityDefinition(
        "Bearer",
        new OpenApiSecurityScheme
        {
            Name = "Authorization",
            Type = SecuritySchemeType.Http,
            Scheme = "bearer",
            BearerFormat = "JWT",
            In = ParameterLocation.Header,
            Description = "Nhập JWT access token của Roomify."
        });

    options.AddSecurityRequirement(document =>
        new OpenApiSecurityRequirement
        {
            [new OpenApiSecuritySchemeReference(
                "Bearer",
                document)] = []
        });
});

//GLOBAL EXCEPTION HANDLING

builder.Services.AddProblemDetails();

builder.Services.AddExceptionHandler<GlobalExceptionHandler>();

//DATABASE

var connectionString =
    builder.Configuration.GetConnectionString("RoomifyDb")
    ?? throw new InvalidOperationException(
        "Connection string 'RoomifyDb' was not found."
    );

builder.Services.AddDbContext<RoomifyDbContext>(options =>
    options.UseSqlServer(connectionString));

//JWT OPTIONS

builder.Services.Configure<JwtOptions>(
    builder.Configuration.GetSection("Jwt"));

var jwtKey =
    builder.Configuration["Jwt:Key"]
    ?? throw new InvalidOperationException(
        "JWT Key was not found."
    );

var jwtIssuer =
    builder.Configuration["Jwt:Issuer"]
    ?? throw new InvalidOperationException(
        "JWT Issuer was not found."
    );

var jwtAudience =
    builder.Configuration["Jwt:Audience"]
    ?? throw new InvalidOperationException(
        "JWT Audience was not found."
    );

//CLOUDINARY OPTIONS

builder.Services.Configure<CloudinaryOptions>(
    builder.Configuration.GetSection("Cloudinary"));

builder.Services.AddSingleton(sp =>
{
    var options = sp.GetRequiredService<
        IOptions<CloudinaryOptions>>().Value;

    if (string.IsNullOrWhiteSpace(options.CloudName) ||
        string.IsNullOrWhiteSpace(options.ApiKey) ||
        string.IsNullOrWhiteSpace(options.ApiSecret))
    {
        throw new InvalidOperationException(
            "Cloudinary configuration is missing.");
    }

    var account = new Account(
        options.CloudName,
        options.ApiKey,
        options.ApiSecret);

    var cloudinary = new Cloudinary(account);

    cloudinary.Api.Secure = true;

    return cloudinary;
});

//APPLICATION SERVICES

builder.Services.AddScoped<IPasswordHasher<User>, PasswordHasher<User>>();

builder.Services.AddScoped<IAuthService, AuthService>();

builder.Services.AddScoped<IJwtTokenService, JwtTokenService>();

builder.Services.AddScoped<IUserService, UserService>();

builder.Services.AddScoped<ICatalogService, CatalogService>();

builder.Services.AddScoped<ILandlordPropertyService, LandlordPropertyService>();

builder.Services.AddScoped<IImageStorageService, CloudinaryImageStorageService>();

builder.Services.AddScoped<IRoomImageService, RoomImageService>();

builder.Services.AddScoped<IRoomDiscoveryService, RoomDiscoveryService>();

builder.Services.AddScoped<ISavedRoomService, SavedRoomService>();

builder.Services.AddScoped<IViewingAppointmentService, ViewingAppointmentService>();

builder.Services.AddScoped<IRentalRequestService, RentalRequestService>();

builder.Services.AddScoped<IRentalContractService, RentalContractService>();

builder.Services.AddScoped<IConversationService, ConversationService>();

builder.Services.AddScoped<IMessageService, MessageService>();

builder.Services.AddScoped<INotificationService, NotificationService>();

builder.Services.AddScoped<IReviewService, ReviewService>();

builder.Services.AddScoped<IReportService, ReportService>();

builder.Services.AddScoped<IPaymentService, PaymentService>();

builder.Services.AddScoped<IPasswordResetEmailSender, SmtpPasswordResetEmailSender>();
builder.Services.AddScoped<IAdminUserService, AdminUserService>();
builder.Services.AddScoped<IAdminRoomService, AdminRoomService>();
builder.Services.AddScoped<IAdminReportService, AdminReportService>();
builder.Services.AddScoped<IAdminCatalogService, AdminCatalogService>();
builder.Services.AddScoped<IAdminDashboardService, AdminDashboardService>();
builder.Services.AddScoped<IAdminReviewService, AdminReviewService>();
builder.Services.AddScoped<IAdminContractService, AdminContractService>();
builder.Services.AddScoped<IAdminPaymentService, AdminPaymentService>();
builder.Services.AddScoped<IAdminStatisticsService, AdminStatisticsService>();
//AUTHENTICATION - JWT BEARER

builder.Services
    .AddAuthentication(
        JwtBearerDefaults.AuthenticationScheme)
    .AddJwtBearer(options =>
    {
        options.MapInboundClaims = false;

        options.TokenValidationParameters =
            new TokenValidationParameters
            {
                ValidateIssuer = true,
                ValidIssuer = jwtIssuer,

                ValidateAudience = true,
                ValidAudience = jwtAudience,

                ValidateLifetime = true,

                ValidateIssuerSigningKey = true,

                IssuerSigningKey =
                    new SymmetricSecurityKey(
                        Encoding.UTF8.GetBytes(jwtKey)),

                ClockSkew = TimeSpan.Zero,

                NameClaimType = "name",

                RoleClaimType = "role"
            };

        options.Events = new JwtBearerEvents
        {
            // Kiểm tra trạng thái và phiên bản bảo mật của tài khoản.
            OnTokenValidated = async context =>
            {
                // ==================================================
                // 01. KIỂM TRA JWT CLAIMS
                // ==================================================

                var userIdValue =
                    context.Principal?.FindFirst("sub")?.Value;

                var securityVersionValue =
                    context.Principal?.FindFirst("security_version")?.Value;

                var sessionIdValue =
                    context.Principal?.FindFirst("session_id")?.Value;

                if (!long.TryParse(userIdValue, out var userId) ||
                    userId <= 0 ||
                    !int.TryParse(
                        securityVersionValue,
                        out var securityVersion) ||
                    securityVersion < 1 ||
                    !Guid.TryParse(sessionIdValue, out var sessionId) ||
                    sessionId == Guid.Empty)
                {
                    context.Fail(
                        "Thông tin phiên đăng nhập không hợp lệ.");

                    return;
                }

                // ==================================================
                // 02. KIỂM TRA TÀI KHOẢN VÀ PHIÊN ĐĂNG NHẬP
                // ==================================================

                var dbContext = context.HttpContext.RequestServices
                    .GetRequiredService<RoomifyDbContext>();

                var now = DateTime.UtcNow;

                var user = await dbContext.Users
                    .AsNoTracking()
                    .Where(x => x.UserId == userId)
                    .Select(x => new
                    {
                        x.Status,
                        x.SecurityVersion,
                        x.MustChangePassword,
                        x.TemporaryPasswordExpiresAt,

                        // Kiểm tra phiên đăng nhập còn hiệu lực.
                        HasActiveSession = x.RefreshTokens.Any(token =>
                            token.SessionId == sessionId &&
                            token.RevokedAt == null &&
                            token.ExpiresAt > now)
                    })
                    .SingleOrDefaultAsync(
                        context.HttpContext.RequestAborted);

                if (user is null)
                {
                    context.Fail(
                        "Tài khoản không tồn tại.");

                    return;
                }

                if (user.Status != "ACTIVE")
                {
                    context.Fail(
                        "Tài khoản không còn hoạt động.");

                    return;
                }

                if (user.SecurityVersion != securityVersion)
                {
                    context.Fail(
                        "Phiên đăng nhập đã hết hiệu lực.");

                    return;
                }

                if (!user.HasActiveSession)
                {
                    context.Fail(
                        "Phiên đăng nhập đã bị thu hồi hoặc hết hạn.");

                    return;
                }

                // ==================================================
                // 03. KIỂM TRA MẬT KHẨU TẠM THỜI
                // ==================================================

                if (user.MustChangePassword &&
                    (
                        !user.TemporaryPasswordExpiresAt.HasValue ||
                        user.TemporaryPasswordExpiresAt.Value <= now
                    ))
                {
                    context.Fail(
                        "Mật khẩu tạm thời đã hết hạn.");

                    return;
                }

                // ==================================================
                // 04. LƯU TRẠNG THÁI BẢO MẬT CHO REQUEST
                // ==================================================

                context.HttpContext.Items["MustChangePassword"] =
                    user.MustChangePassword;

                context.HttpContext.Items["TemporaryPasswordExpiresAt"] =
                    user.TemporaryPasswordExpiresAt;
            },
            OnChallenge = async context =>
            {
                // Ngăn middleware trả response 401 mặc định
                context.HandleResponse();

                context.Response.StatusCode =
                    StatusCodes.Status401Unauthorized;

                context.Response.ContentType =
                    "application/json";

                var response = new ApiErrorResponse
                {
                    StatusCode =
                        StatusCodes.Status401Unauthorized,

                    ErrorCode =
                        "UNAUTHORIZED",

                    Message =
                        "Bạn chưa đăng nhập hoặc token không hợp lệ.",

                    Errors = null,

                    TraceId =
                        context.HttpContext.TraceIdentifier,

                    Timestamp =
                        DateTime.UtcNow
                };

                await context.Response.WriteAsJsonAsync(
                    response);
            },

            // Đã đăng nhập nhưng không đúng quyền
            OnForbidden = async context =>
            {
                context.Response.StatusCode =
                    StatusCodes.Status403Forbidden;

                context.Response.ContentType =
                    "application/json";

                var response = new ApiErrorResponse
                {
                    StatusCode =
                        StatusCodes.Status403Forbidden,

                    ErrorCode =
                        "ACCESS_DENIED",

                    Message =
                        "Bạn không có quyền thực hiện chức năng này.",

                    Errors = null,

                    TraceId =
                        context.HttpContext.TraceIdentifier,

                    Timestamp =
                        DateTime.UtcNow
                };

                await context.Response.WriteAsJsonAsync(
                    response);
            }
        };
    });

//AUTHORIZATION

builder.Services.AddAuthorization();

//BUILD APPLICATION

var app = builder.Build();

//HTTP PIPELINE

app.UseExceptionHandler();

if (app.Environment.IsDevelopment())
{
    app.MapOpenApi();

    app.UseSwagger();

    app.UseSwaggerUI();
}

if (!app.Environment.IsDevelopment())
    app.UseHttpsRedirection();

app.UseAuthentication();

// ======================================================
// FORCED PASSWORD CHANGE SECURITY GATE
// ======================================================

app.Use(async (context, next) =>
{
    var isAuthenticated =
        context.User.Identity?.IsAuthenticated == true;

    var mustChangePassword =
        context.Items.TryGetValue(
            "MustChangePassword",
            out var value)
        && value is true;

    if (isAuthenticated && mustChangePassword)
    {
        var path = context.Request.Path.Value?
            .TrimEnd('/');

        // Chỉ cho phép các API phục vụ đổi mật khẩu
        // và quản lý phiên đăng nhập.
        var isAllowedEndpoint =
            (
                HttpMethods.IsPost(context.Request.Method)
                &&
                (
                    string.Equals(
                        path,
                        "/api/auth/change-password",
                        StringComparison.OrdinalIgnoreCase)
                    ||
                    string.Equals(
                        path,
                        "/api/auth/logout",
                        StringComparison.OrdinalIgnoreCase)
                )
            )
            ||
            (
                HttpMethods.IsGet(context.Request.Method)
                &&
                string.Equals(
                    path,
                    "/api/auth/me",
                    StringComparison.OrdinalIgnoreCase)
            );

        // Chặn toàn bộ API khác cho đến khi đổi mật khẩu.
        if (!isAllowedEndpoint)
        {
            context.Response.StatusCode =
                StatusCodes.Status403Forbidden;

            await context.Response.WriteAsJsonAsync(new
            {
                errorCode = "PASSWORD_CHANGE_REQUIRED",

                message =
                    "Bạn cần đổi mật khẩu tạm thời " +
                    "trước khi tiếp tục sử dụng ứng dụng."
            });

            return;
        }
    }

    await next(context);
});

app.UseAuthorization();

app.MapControllers();

app.Run();