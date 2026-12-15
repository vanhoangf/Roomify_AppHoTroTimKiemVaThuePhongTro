-- ============================================================================
-- ROOMIFYDB FINAL SETUP - SQL SERVER / SSMS / Azure Data Studio
-- Schema: original script.sql (14/12/2026), preserved tables/indexes/checks/FKs
-- Seed: real user-supplied account identities; other records are DEMO DATA,
--       not verified real-world rental properties, university affiliations,
--       phone numbers, identity documents, or financial transactions.
-- University latitude/longitude and property latitude/longitude are approximate
-- DEMO points for distance-filter tests; verify before production.
-- ============================================================================
-- WARNING: Only execute on an EMPTY/NEW SQL Server INSTANCE DATABASE NAME.
--          This script NEVER DROP DATABASE, DROP TABLE or disable constraints.
-- If RoomifyDB exists, script stops execution by SET NOEXEC ON (session-scoped).
-- Open a NEW query session or run SET NOEXEC OFF if you need this connection.
-- This script is NOT intended as an update/migration for an existing RoomifyDB.
--
-- Admin account belongs to role ADMIN; MSSV 2415053122319 is not stored
-- in admin user row since dbo.Users has no AdminStudentCode column.
-- Default login: Roomify@123 for 7 demo accounts (stored using ASP.NET Identity
-- PasswordHasher V3 PBKDF2-HMACSHA512, 100000 rounds, unique salt per user).
-- DO NOT use this known demo password or demo users for a public deployment.
--
-- All datetime2 values generated relative to SYSUTCDATETIME() (UTC).
-- Cloudinary URL slots are NULL if nullable. RoomImages.ImageURL is NOT NULL,
-- so rows contain marked placeholders __CLOUDINARY_TODO_ROOM_xx_yy__.
-- Replace these placeholders after uploading. See final section for UPDATE.
-- ============================================================================
SET NOCOUNT ON;
IF DB_ID(N'RoomifyDB') IS NOT NULL
BEGIN
    RAISERROR(N'RoomifyDB already exists! Aborting to protect current database. Open a new SSMS query window after this.',16,1);
    SET NOEXEC ON;
END
ELSE
BEGIN
    EXEC(N'CREATE DATABASE [RoomifyDB]');
END;
GO
USE [RoomifyDB]
GO
/****** Object:  Table [dbo].[Rooms]    Script Date: 14/12/2026 8:47:10 PM ******/
SET ANSI_NULLS ON
GO
SET QUOTED_IDENTIFIER ON
GO
CREATE TABLE [dbo].[Rooms](
	[RoomID] [bigint] IDENTITY(1,1) NOT NULL,
	[PropertyID] [bigint] NOT NULL,
	[RoomNumber] [nvarchar](50) NULL,
	[Title] [nvarchar](255) NOT NULL,
	[Description] [nvarchar](max) NULL,
	[AreaM2] [decimal](8, 2) NOT NULL,
	[RentPrice] [decimal](18, 2) NOT NULL,
	[DepositAmount] [decimal](18, 2) NULL,
	[ElectricityPrice] [decimal](18, 2) NULL,
	[WaterPrice] [decimal](18, 2) NULL,
	[InternetPrice] [decimal](18, 2) NULL,
	[ServiceFee] [decimal](18, 2) NULL,
	[ParkingFee] [decimal](18, 2) NULL,
	[MaxOccupants] [int] NOT NULL,
	[GenderPreference] [varchar](20) NOT NULL,
	[AvailableFrom] [date] NULL,
	[ListingStatus] [varchar](30) NOT NULL,
	[AvailabilityStatus] [varchar](20) NOT NULL,
	[ViewCount] [int] NOT NULL,
	[ReviewedByUserID] [bigint] NULL,
	[ReviewedAt] [datetime2](7) NULL,
	[RejectionReason] [nvarchar](1000) NULL,
	[PublishedAt] [datetime2](7) NULL,
	[CreatedAt] [datetime2](7) NOT NULL,
	[UpdatedAt] [datetime2](7) NOT NULL,
PRIMARY KEY CLUSTERED 
(
	[RoomID] ASC
)WITH (PAD_INDEX = OFF, STATISTICS_NORECOMPUTE = OFF, IGNORE_DUP_KEY = OFF, ALLOW_ROW_LOCKS = ON, ALLOW_PAGE_LOCKS = ON, OPTIMIZE_FOR_SEQUENTIAL_KEY = OFF) ON [PRIMARY]
) ON [PRIMARY] TEXTIMAGE_ON [PRIMARY]
GO
/****** Object:  Table [dbo].[RentalRequests]    Script Date: 14/12/2026 8:47:10 PM ******/
SET ANSI_NULLS ON
GO
SET QUOTED_IDENTIFIER ON
GO
CREATE TABLE [dbo].[RentalRequests](
	[RentalRequestID] [bigint] IDENTITY(1,1) NOT NULL,
	[RoomID] [bigint] NOT NULL,
	[StudentID] [bigint] NOT NULL,
	[RequestedMoveInDate] [date] NOT NULL,
	[DurationMonths] [int] NULL,
	[Note] [nvarchar](1500) NULL,
	[Status] [varchar](20) NOT NULL,
	[LandlordNote] [nvarchar](1500) NULL,
	[RespondedAt] [datetime2](7) NULL,
	[CreatedAt] [datetime2](7) NOT NULL,
	[UpdatedAt] [datetime2](7) NOT NULL,
PRIMARY KEY CLUSTERED 
(
	[RentalRequestID] ASC
)WITH (PAD_INDEX = OFF, STATISTICS_NORECOMPUTE = OFF, IGNORE_DUP_KEY = OFF, ALLOW_ROW_LOCKS = ON, ALLOW_PAGE_LOCKS = ON, OPTIMIZE_FOR_SEQUENTIAL_KEY = OFF) ON [PRIMARY],
 CONSTRAINT [UQ_RentalRequests_Request_Room] UNIQUE NONCLUSTERED 
(
	[RentalRequestID] ASC,
	[RoomID] ASC
)WITH (PAD_INDEX = OFF, STATISTICS_NORECOMPUTE = OFF, IGNORE_DUP_KEY = OFF, ALLOW_ROW_LOCKS = ON, ALLOW_PAGE_LOCKS = ON, OPTIMIZE_FOR_SEQUENTIAL_KEY = OFF) ON [PRIMARY]
) ON [PRIMARY]
GO
/****** Object:  Table [dbo].[RentalContracts]    Script Date: 14/12/2026 8:47:10 PM ******/
SET ANSI_NULLS ON
GO
SET QUOTED_IDENTIFIER ON
GO
CREATE TABLE [dbo].[RentalContracts](
	[ContractID] [bigint] IDENTITY(1,1) NOT NULL,
	[RentalRequestID] [bigint] NOT NULL,
	[ContractCode] [varchar](50) NOT NULL,
	[RoomID] [bigint] NOT NULL,
	[StartDate] [date] NOT NULL,
	[EndDate] [date] NULL,
	[MonthlyRent] [decimal](18, 2) NOT NULL,
	[DepositAmount] [decimal](18, 2) NOT NULL,
	[Terms] [nvarchar](max) NULL,
	[ContractFileURL] [nvarchar](1000) NULL,
	[Status] [varchar](20) NOT NULL,
	[CreatedAt] [datetime2](7) NOT NULL,
	[ActivatedAt] [datetime2](7) NULL,
	[CompletedAt] [datetime2](7) NULL,
	[CancelledAt] [datetime2](7) NULL,
PRIMARY KEY CLUSTERED 
(
	[ContractID] ASC
)WITH (PAD_INDEX = OFF, STATISTICS_NORECOMPUTE = OFF, IGNORE_DUP_KEY = OFF, ALLOW_ROW_LOCKS = ON, ALLOW_PAGE_LOCKS = ON, OPTIMIZE_FOR_SEQUENTIAL_KEY = OFF) ON [PRIMARY],
 CONSTRAINT [UQ_RentalContracts_ContractCode] UNIQUE NONCLUSTERED 
(
	[ContractCode] ASC
)WITH (PAD_INDEX = OFF, STATISTICS_NORECOMPUTE = OFF, IGNORE_DUP_KEY = OFF, ALLOW_ROW_LOCKS = ON, ALLOW_PAGE_LOCKS = ON, OPTIMIZE_FOR_SEQUENTIAL_KEY = OFF) ON [PRIMARY],
 CONSTRAINT [UQ_RentalContracts_RentalRequestID] UNIQUE NONCLUSTERED 
(
	[RentalRequestID] ASC
)WITH (PAD_INDEX = OFF, STATISTICS_NORECOMPUTE = OFF, IGNORE_DUP_KEY = OFF, ALLOW_ROW_LOCKS = ON, ALLOW_PAGE_LOCKS = ON, OPTIMIZE_FOR_SEQUENTIAL_KEY = OFF) ON [PRIMARY]
) ON [PRIMARY] TEXTIMAGE_ON [PRIMARY]
GO
/****** Object:  Table [dbo].[Properties]    Script Date: 14/12/2026 8:47:10 PM ******/
SET ANSI_NULLS ON
GO
SET QUOTED_IDENTIFIER ON
GO
CREATE TABLE [dbo].[Properties](
	[PropertyID] [bigint] IDENTITY(1,1) NOT NULL,
	[LandlordID] [bigint] NOT NULL,
	[PropertyTypeID] [int] NOT NULL,
	[PropertyName] [nvarchar](255) NOT NULL,
	[Description] [nvarchar](2000) NULL,
	[ProvinceID] [int] NOT NULL,
	[WardID] [int] NOT NULL,
	[AddressLine] [nvarchar](500) NOT NULL,
	[Latitude] [decimal](10, 7) NULL,
	[Longitude] [decimal](10, 7) NULL,
	[Status] [varchar](20) NOT NULL,
	[CreatedAt] [datetime2](7) NOT NULL,
	[UpdatedAt] [datetime2](7) NOT NULL,
PRIMARY KEY CLUSTERED 
(
	[PropertyID] ASC
)WITH (PAD_INDEX = OFF, STATISTICS_NORECOMPUTE = OFF, IGNORE_DUP_KEY = OFF, ALLOW_ROW_LOCKS = ON, ALLOW_PAGE_LOCKS = ON, OPTIMIZE_FOR_SEQUENTIAL_KEY = OFF) ON [PRIMARY]
) ON [PRIMARY]
GO
/****** Object:  View [dbo].[vw_RentalContractDetails]    Script Date: 14/12/2026 8:47:10 PM ******/
SET ANSI_NULLS ON
GO
SET QUOTED_IDENTIFIER ON
GO

-- View tien loi cho API/Admin: StudentID va LandlordID duoc suy ra thay vi luu lap trong hop dong.
CREATE VIEW [dbo].[vw_RentalContractDetails]
AS
SELECT
    RC.ContractID,
    RC.RentalRequestID,
    RC.ContractCode,
    RC.RoomID,
    RR.StudentID,
    P.LandlordID,
    RC.StartDate,
    RC.EndDate,
    RC.MonthlyRent,
    RC.DepositAmount,
    RC.Terms,
    RC.ContractFileURL,
    RC.Status,
    RC.CreatedAt,
    RC.ActivatedAt,
    RC.CompletedAt,
    RC.CancelledAt
FROM RentalContracts RC
INNER JOIN RentalRequests RR ON RR.RentalRequestID = RC.RentalRequestID
                              AND RR.RoomID = RC.RoomID
INNER JOIN Rooms R ON R.RoomID = RC.RoomID
INNER JOIN Properties P ON P.PropertyID = R.PropertyID;

GO
/****** Object:  Table [dbo].[Amenities]    Script Date: 14/12/2026 8:47:10 PM ******/
SET ANSI_NULLS ON
GO
SET QUOTED_IDENTIFIER ON
GO
CREATE TABLE [dbo].[Amenities](
	[AmenityID] [int] IDENTITY(1,1) NOT NULL,
	[AmenityName] [nvarchar](100) NOT NULL,
	[IconURL] [nvarchar](500) NULL,
	[IsActive] [bit] NOT NULL,
PRIMARY KEY CLUSTERED 
(
	[AmenityID] ASC
)WITH (PAD_INDEX = OFF, STATISTICS_NORECOMPUTE = OFF, IGNORE_DUP_KEY = OFF, ALLOW_ROW_LOCKS = ON, ALLOW_PAGE_LOCKS = ON, OPTIMIZE_FOR_SEQUENTIAL_KEY = OFF) ON [PRIMARY],
 CONSTRAINT [UQ_Amenities_AmenityName] UNIQUE NONCLUSTERED 
(
	[AmenityName] ASC
)WITH (PAD_INDEX = OFF, STATISTICS_NORECOMPUTE = OFF, IGNORE_DUP_KEY = OFF, ALLOW_ROW_LOCKS = ON, ALLOW_PAGE_LOCKS = ON, OPTIMIZE_FOR_SEQUENTIAL_KEY = OFF) ON [PRIMARY]
) ON [PRIMARY]
GO
/****** Object:  Table [dbo].[Conversations]    Script Date: 14/12/2026 8:47:10 PM ******/
SET ANSI_NULLS ON
GO
SET QUOTED_IDENTIFIER ON
GO
CREATE TABLE [dbo].[Conversations](
	[ConversationID] [bigint] IDENTITY(1,1) NOT NULL,
	[RoomID] [bigint] NOT NULL,
	[StudentID] [bigint] NOT NULL,
	[LastMessageAt] [datetime2](7) NULL,
	[CreatedAt] [datetime2](7) NOT NULL,
PRIMARY KEY CLUSTERED 
(
	[ConversationID] ASC
)WITH (PAD_INDEX = OFF, STATISTICS_NORECOMPUTE = OFF, IGNORE_DUP_KEY = OFF, ALLOW_ROW_LOCKS = ON, ALLOW_PAGE_LOCKS = ON, OPTIMIZE_FOR_SEQUENTIAL_KEY = OFF) ON [PRIMARY],
 CONSTRAINT [UQ_Conversations_Room_Student] UNIQUE NONCLUSTERED 
(
	[RoomID] ASC,
	[StudentID] ASC
)WITH (PAD_INDEX = OFF, STATISTICS_NORECOMPUTE = OFF, IGNORE_DUP_KEY = OFF, ALLOW_ROW_LOCKS = ON, ALLOW_PAGE_LOCKS = ON, OPTIMIZE_FOR_SEQUENTIAL_KEY = OFF) ON [PRIMARY]
) ON [PRIMARY]
GO
/****** Object:  Table [dbo].[LandlordProfiles]    Script Date: 14/12/2026 8:47:10 PM ******/
SET ANSI_NULLS ON
GO
SET QUOTED_IDENTIFIER ON
GO
CREATE TABLE [dbo].[LandlordProfiles](
	[LandlordID] [bigint] IDENTITY(1,1) NOT NULL,
	[UserID] [bigint] NOT NULL,
	[IdentityNumber] [varchar](30) NULL,
	[IdentityDocumentURL] [nvarchar](1000) NULL,
	[IsVerified] [bit] NOT NULL,
	[VerifiedByUserID] [bigint] NULL,
	[VerifiedAt] [datetime2](7) NULL,
	[CreatedAt] [datetime2](7) NOT NULL,
	[UpdatedAt] [datetime2](7) NOT NULL,
	[AllowPhoneContact] [bit] NOT NULL,
PRIMARY KEY CLUSTERED 
(
	[LandlordID] ASC
)WITH (PAD_INDEX = OFF, STATISTICS_NORECOMPUTE = OFF, IGNORE_DUP_KEY = OFF, ALLOW_ROW_LOCKS = ON, ALLOW_PAGE_LOCKS = ON, OPTIMIZE_FOR_SEQUENTIAL_KEY = OFF) ON [PRIMARY],
 CONSTRAINT [UQ_LandlordProfiles_UserID] UNIQUE NONCLUSTERED 
(
	[UserID] ASC
)WITH (PAD_INDEX = OFF, STATISTICS_NORECOMPUTE = OFF, IGNORE_DUP_KEY = OFF, ALLOW_ROW_LOCKS = ON, ALLOW_PAGE_LOCKS = ON, OPTIMIZE_FOR_SEQUENTIAL_KEY = OFF) ON [PRIMARY]
) ON [PRIMARY]
GO
/****** Object:  Table [dbo].[Messages]    Script Date: 14/12/2026 8:47:10 PM ******/
SET ANSI_NULLS ON
GO
SET QUOTED_IDENTIFIER ON
GO
CREATE TABLE [dbo].[Messages](
	[MessageID] [bigint] IDENTITY(1,1) NOT NULL,
	[ConversationID] [bigint] NOT NULL,
	[SenderUserID] [bigint] NOT NULL,
	[Content] [nvarchar](2000) NULL,
	[ImageURL] [nvarchar](1000) NULL,
	[MessageType] [varchar](20) NOT NULL,
	[IsRead] [bit] NOT NULL,
	[ReadAt] [datetime2](7) NULL,
	[SentAt] [datetime2](7) NOT NULL,
PRIMARY KEY CLUSTERED 
(
	[MessageID] ASC
)WITH (PAD_INDEX = OFF, STATISTICS_NORECOMPUTE = OFF, IGNORE_DUP_KEY = OFF, ALLOW_ROW_LOCKS = ON, ALLOW_PAGE_LOCKS = ON, OPTIMIZE_FOR_SEQUENTIAL_KEY = OFF) ON [PRIMARY]
) ON [PRIMARY]
GO
/****** Object:  Table [dbo].[Notifications]    Script Date: 14/12/2026 8:47:10 PM ******/
SET ANSI_NULLS ON
GO
SET QUOTED_IDENTIFIER ON
GO
CREATE TABLE [dbo].[Notifications](
	[NotificationID] [bigint] IDENTITY(1,1) NOT NULL,
	[UserID] [bigint] NOT NULL,
	[NotificationType] [varchar](50) NULL,
	[Title] [nvarchar](255) NOT NULL,
	[Message] [nvarchar](1000) NOT NULL,
	[RelatedEntityType] [varchar](50) NULL,
	[RelatedEntityID] [bigint] NULL,
	[IsRead] [bit] NOT NULL,
	[ReadAt] [datetime2](7) NULL,
	[CreatedAt] [datetime2](7) NOT NULL,
PRIMARY KEY CLUSTERED 
(
	[NotificationID] ASC
)WITH (PAD_INDEX = OFF, STATISTICS_NORECOMPUTE = OFF, IGNORE_DUP_KEY = OFF, ALLOW_ROW_LOCKS = ON, ALLOW_PAGE_LOCKS = ON, OPTIMIZE_FOR_SEQUENTIAL_KEY = OFF) ON [PRIMARY]
) ON [PRIMARY]
GO
/****** Object:  Table [dbo].[PasswordResetTokens]    Script Date: 14/12/2026 8:47:10 PM ******/
SET ANSI_NULLS ON
GO
SET QUOTED_IDENTIFIER ON
GO
CREATE TABLE [dbo].[PasswordResetTokens](
	[PasswordResetTokenID] [bigint] IDENTITY(1,1) NOT NULL,
	[UserID] [bigint] NOT NULL,
	[TokenHash] [varchar](500) NOT NULL,
	[ExpiresAt] [datetime2](7) NOT NULL,
	[UsedAt] [datetime2](7) NULL,
	[CreatedAt] [datetime2](7) NOT NULL,
	[RequestedByUserID] [bigint] NULL,
	[Reason] [nvarchar](500) NULL,
PRIMARY KEY CLUSTERED 
(
	[PasswordResetTokenID] ASC
)WITH (PAD_INDEX = OFF, STATISTICS_NORECOMPUTE = OFF, IGNORE_DUP_KEY = OFF, ALLOW_ROW_LOCKS = ON, ALLOW_PAGE_LOCKS = ON, OPTIMIZE_FOR_SEQUENTIAL_KEY = OFF) ON [PRIMARY],
 CONSTRAINT [UQ_PasswordResetTokens_TokenHash] UNIQUE NONCLUSTERED 
(
	[TokenHash] ASC
)WITH (PAD_INDEX = OFF, STATISTICS_NORECOMPUTE = OFF, IGNORE_DUP_KEY = OFF, ALLOW_ROW_LOCKS = ON, ALLOW_PAGE_LOCKS = ON, OPTIMIZE_FOR_SEQUENTIAL_KEY = OFF) ON [PRIMARY]
) ON [PRIMARY]
GO
/****** Object:  Table [dbo].[Payments]    Script Date: 14/12/2026 8:47:10 PM ******/
SET ANSI_NULLS ON
GO
SET QUOTED_IDENTIFIER ON
GO
CREATE TABLE [dbo].[Payments](
	[PaymentID] [bigint] IDENTITY(1,1) NOT NULL,
	[ContractID] [bigint] NOT NULL,
	[PaymentType] [varchar](20) NOT NULL,
	[Amount] [decimal](18, 2) NOT NULL,
	[DueDate] [date] NULL,
	[PaymentMethod] [varchar](30) NULL,
	[Status] [varchar](20) NOT NULL,
	[TransactionReference] [varchar](150) NULL,
	[ProofImageURL] [nvarchar](1000) NULL,
	[Note] [nvarchar](1000) NULL,
	[ConfirmedByUserID] [bigint] NULL,
	[ConfirmedAt] [datetime2](7) NULL,
	[PaidAt] [datetime2](7) NULL,
	[CreatedAt] [datetime2](7) NOT NULL,
	[UpdatedAt] [datetime2](7) NOT NULL,
PRIMARY KEY CLUSTERED 
(
	[PaymentID] ASC
)WITH (PAD_INDEX = OFF, STATISTICS_NORECOMPUTE = OFF, IGNORE_DUP_KEY = OFF, ALLOW_ROW_LOCKS = ON, ALLOW_PAGE_LOCKS = ON, OPTIMIZE_FOR_SEQUENTIAL_KEY = OFF) ON [PRIMARY]
) ON [PRIMARY]
GO
/****** Object:  Table [dbo].[PropertyTypes]    Script Date: 14/12/2026 8:47:10 PM ******/
SET ANSI_NULLS ON
GO
SET QUOTED_IDENTIFIER ON
GO
CREATE TABLE [dbo].[PropertyTypes](
	[PropertyTypeID] [int] IDENTITY(1,1) NOT NULL,
	[TypeName] [nvarchar](100) NOT NULL,
	[IsActive] [bit] NOT NULL,
PRIMARY KEY CLUSTERED 
(
	[PropertyTypeID] ASC
)WITH (PAD_INDEX = OFF, STATISTICS_NORECOMPUTE = OFF, IGNORE_DUP_KEY = OFF, ALLOW_ROW_LOCKS = ON, ALLOW_PAGE_LOCKS = ON, OPTIMIZE_FOR_SEQUENTIAL_KEY = OFF) ON [PRIMARY],
 CONSTRAINT [UQ_PropertyTypes_TypeName] UNIQUE NONCLUSTERED 
(
	[TypeName] ASC
)WITH (PAD_INDEX = OFF, STATISTICS_NORECOMPUTE = OFF, IGNORE_DUP_KEY = OFF, ALLOW_ROW_LOCKS = ON, ALLOW_PAGE_LOCKS = ON, OPTIMIZE_FOR_SEQUENTIAL_KEY = OFF) ON [PRIMARY]
) ON [PRIMARY]
GO
/****** Object:  Table [dbo].[Provinces]    Script Date: 14/12/2026 8:47:10 PM ******/
SET ANSI_NULLS ON
GO
SET QUOTED_IDENTIFIER ON
GO
CREATE TABLE [dbo].[Provinces](
	[ProvinceID] [int] IDENTITY(1,1) NOT NULL,
	[ProvinceCode] [varchar](20) NULL,
	[ProvinceName] [nvarchar](150) NOT NULL,
	[ProvinceType] [varchar](20) NOT NULL,
	[IsActive] [bit] NOT NULL,
PRIMARY KEY CLUSTERED 
(
	[ProvinceID] ASC
)WITH (PAD_INDEX = OFF, STATISTICS_NORECOMPUTE = OFF, IGNORE_DUP_KEY = OFF, ALLOW_ROW_LOCKS = ON, ALLOW_PAGE_LOCKS = ON, OPTIMIZE_FOR_SEQUENTIAL_KEY = OFF) ON [PRIMARY],
 CONSTRAINT [UQ_Provinces_Name] UNIQUE NONCLUSTERED 
(
	[ProvinceName] ASC
)WITH (PAD_INDEX = OFF, STATISTICS_NORECOMPUTE = OFF, IGNORE_DUP_KEY = OFF, ALLOW_ROW_LOCKS = ON, ALLOW_PAGE_LOCKS = ON, OPTIMIZE_FOR_SEQUENTIAL_KEY = OFF) ON [PRIMARY]
) ON [PRIMARY]
GO
/****** Object:  Table [dbo].[RefreshTokens]    Script Date: 14/12/2026 8:47:10 PM ******/
SET ANSI_NULLS ON
GO
SET QUOTED_IDENTIFIER ON
GO
CREATE TABLE [dbo].[RefreshTokens](
	[RefreshTokenID] [bigint] IDENTITY(1,1) NOT NULL,
	[UserID] [bigint] NOT NULL,
	[TokenHash] [varchar](500) NOT NULL,
	[ExpiresAt] [datetime2](7) NOT NULL,
	[RevokedAt] [datetime2](7) NULL,
	[CreatedAt] [datetime2](7) NOT NULL,
	[SessionId] [uniqueidentifier] NOT NULL,
PRIMARY KEY CLUSTERED 
(
	[RefreshTokenID] ASC
)WITH (PAD_INDEX = OFF, STATISTICS_NORECOMPUTE = OFF, IGNORE_DUP_KEY = OFF, ALLOW_ROW_LOCKS = ON, ALLOW_PAGE_LOCKS = ON, OPTIMIZE_FOR_SEQUENTIAL_KEY = OFF) ON [PRIMARY],
 CONSTRAINT [UQ_RefreshTokens_TokenHash] UNIQUE NONCLUSTERED 
(
	[TokenHash] ASC
)WITH (PAD_INDEX = OFF, STATISTICS_NORECOMPUTE = OFF, IGNORE_DUP_KEY = OFF, ALLOW_ROW_LOCKS = ON, ALLOW_PAGE_LOCKS = ON, OPTIMIZE_FOR_SEQUENTIAL_KEY = OFF) ON [PRIMARY]
) ON [PRIMARY]
GO
/****** Object:  Table [dbo].[Reports]    Script Date: 14/12/2026 8:47:10 PM ******/
SET ANSI_NULLS ON
GO
SET QUOTED_IDENTIFIER ON
GO
CREATE TABLE [dbo].[Reports](
	[ReportID] [bigint] IDENTITY(1,1) NOT NULL,
	[ReporterUserID] [bigint] NOT NULL,
	[RoomID] [bigint] NOT NULL,
	[Reason] [nvarchar](255) NOT NULL,
	[Description] [nvarchar](2000) NULL,
	[Status] [varchar](20) NOT NULL,
	[AdminNote] [nvarchar](2000) NULL,
	[ResolvedByUserID] [bigint] NULL,
	[ResolvedAt] [datetime2](7) NULL,
	[CreatedAt] [datetime2](7) NOT NULL,
PRIMARY KEY CLUSTERED 
(
	[ReportID] ASC
)WITH (PAD_INDEX = OFF, STATISTICS_NORECOMPUTE = OFF, IGNORE_DUP_KEY = OFF, ALLOW_ROW_LOCKS = ON, ALLOW_PAGE_LOCKS = ON, OPTIMIZE_FOR_SEQUENTIAL_KEY = OFF) ON [PRIMARY]
) ON [PRIMARY]
GO
/****** Object:  Table [dbo].[Reviews]    Script Date: 14/12/2026 8:47:10 PM ******/
SET ANSI_NULLS ON
GO
SET QUOTED_IDENTIFIER ON
GO
CREATE TABLE [dbo].[Reviews](
	[ReviewID] [bigint] IDENTITY(1,1) NOT NULL,
	[ContractID] [bigint] NOT NULL,
	[Rating] [tinyint] NOT NULL,
	[Comment] [nvarchar](2000) NULL,
	[Status] [varchar](20) NOT NULL,
	[ModeratedByUserID] [bigint] NULL,
	[ModeratedAt] [datetime2](7) NULL,
	[CreatedAt] [datetime2](7) NOT NULL,
	[UpdatedAt] [datetime2](7) NOT NULL,
PRIMARY KEY CLUSTERED 
(
	[ReviewID] ASC
)WITH (PAD_INDEX = OFF, STATISTICS_NORECOMPUTE = OFF, IGNORE_DUP_KEY = OFF, ALLOW_ROW_LOCKS = ON, ALLOW_PAGE_LOCKS = ON, OPTIMIZE_FOR_SEQUENTIAL_KEY = OFF) ON [PRIMARY],
 CONSTRAINT [UQ_Reviews_ContractID] UNIQUE NONCLUSTERED 
(
	[ContractID] ASC
)WITH (PAD_INDEX = OFF, STATISTICS_NORECOMPUTE = OFF, IGNORE_DUP_KEY = OFF, ALLOW_ROW_LOCKS = ON, ALLOW_PAGE_LOCKS = ON, OPTIMIZE_FOR_SEQUENTIAL_KEY = OFF) ON [PRIMARY]
) ON [PRIMARY]
GO
/****** Object:  Table [dbo].[Roles]    Script Date: 14/12/2026 8:47:10 PM ******/
SET ANSI_NULLS ON
GO
SET QUOTED_IDENTIFIER ON
GO
CREATE TABLE [dbo].[Roles](
	[RoleID] [int] IDENTITY(1,1) NOT NULL,
	[RoleCode] [varchar](30) NOT NULL,
	[RoleName] [nvarchar](100) NOT NULL,
PRIMARY KEY CLUSTERED 
(
	[RoleID] ASC
)WITH (PAD_INDEX = OFF, STATISTICS_NORECOMPUTE = OFF, IGNORE_DUP_KEY = OFF, ALLOW_ROW_LOCKS = ON, ALLOW_PAGE_LOCKS = ON, OPTIMIZE_FOR_SEQUENTIAL_KEY = OFF) ON [PRIMARY],
 CONSTRAINT [UQ_Roles_RoleCode] UNIQUE NONCLUSTERED 
(
	[RoleCode] ASC
)WITH (PAD_INDEX = OFF, STATISTICS_NORECOMPUTE = OFF, IGNORE_DUP_KEY = OFF, ALLOW_ROW_LOCKS = ON, ALLOW_PAGE_LOCKS = ON, OPTIMIZE_FOR_SEQUENTIAL_KEY = OFF) ON [PRIMARY]
) ON [PRIMARY]
GO
/****** Object:  Table [dbo].[RoomAmenities]    Script Date: 14/12/2026 8:47:10 PM ******/
SET ANSI_NULLS ON
GO
SET QUOTED_IDENTIFIER ON
GO
CREATE TABLE [dbo].[RoomAmenities](
	[RoomID] [bigint] NOT NULL,
	[AmenityID] [int] NOT NULL,
 CONSTRAINT [PK_RoomAmenities] PRIMARY KEY CLUSTERED 
(
	[RoomID] ASC,
	[AmenityID] ASC
)WITH (PAD_INDEX = OFF, STATISTICS_NORECOMPUTE = OFF, IGNORE_DUP_KEY = OFF, ALLOW_ROW_LOCKS = ON, ALLOW_PAGE_LOCKS = ON, OPTIMIZE_FOR_SEQUENTIAL_KEY = OFF) ON [PRIMARY]
) ON [PRIMARY]
GO
/****** Object:  Table [dbo].[RoomImages]    Script Date: 14/12/2026 8:47:10 PM ******/
SET ANSI_NULLS ON
GO
SET QUOTED_IDENTIFIER ON
GO
CREATE TABLE [dbo].[RoomImages](
	[ImageID] [bigint] IDENTITY(1,1) NOT NULL,
	[RoomID] [bigint] NOT NULL,
	[ImageURL] [nvarchar](1000) NOT NULL,
	[PublicId] [nvarchar](500) NULL,
	[IsPrimary] [bit] NOT NULL,
	[SortOrder] [int] NOT NULL,
	[CreatedAt] [datetime2](7) NOT NULL,
PRIMARY KEY CLUSTERED 
(
	[ImageID] ASC
)WITH (PAD_INDEX = OFF, STATISTICS_NORECOMPUTE = OFF, IGNORE_DUP_KEY = OFF, ALLOW_ROW_LOCKS = ON, ALLOW_PAGE_LOCKS = ON, OPTIMIZE_FOR_SEQUENTIAL_KEY = OFF) ON [PRIMARY]
) ON [PRIMARY]
GO
/****** Object:  Table [dbo].[RoomViewHistories]    Script Date: 14/12/2026 8:47:10 PM ******/
SET ANSI_NULLS ON
GO
SET QUOTED_IDENTIFIER ON
GO
CREATE TABLE [dbo].[RoomViewHistories](
	[RoomViewHistoryID] [bigint] IDENTITY(1,1) NOT NULL,
	[StudentID] [bigint] NOT NULL,
	[RoomID] [bigint] NOT NULL,
	[FirstViewedAt] [datetime2](7) NOT NULL,
	[LastViewedAt] [datetime2](7) NOT NULL,
	[ViewCount] [int] NOT NULL,
PRIMARY KEY CLUSTERED 
(
	[RoomViewHistoryID] ASC
)WITH (PAD_INDEX = OFF, STATISTICS_NORECOMPUTE = OFF, IGNORE_DUP_KEY = OFF, ALLOW_ROW_LOCKS = ON, ALLOW_PAGE_LOCKS = ON, OPTIMIZE_FOR_SEQUENTIAL_KEY = OFF) ON [PRIMARY],
 CONSTRAINT [UQ_RoomViewHistories_Student_Room] UNIQUE NONCLUSTERED 
(
	[StudentID] ASC,
	[RoomID] ASC
)WITH (PAD_INDEX = OFF, STATISTICS_NORECOMPUTE = OFF, IGNORE_DUP_KEY = OFF, ALLOW_ROW_LOCKS = ON, ALLOW_PAGE_LOCKS = ON, OPTIMIZE_FOR_SEQUENTIAL_KEY = OFF) ON [PRIMARY]
) ON [PRIMARY]
GO
/****** Object:  Table [dbo].[SavedRooms]    Script Date: 14/12/2026 8:47:10 PM ******/
SET ANSI_NULLS ON
GO
SET QUOTED_IDENTIFIER ON
GO
CREATE TABLE [dbo].[SavedRooms](
	[StudentID] [bigint] NOT NULL,
	[RoomID] [bigint] NOT NULL,
	[SavedAt] [datetime2](7) NOT NULL,
 CONSTRAINT [PK_SavedRooms] PRIMARY KEY CLUSTERED 
(
	[StudentID] ASC,
	[RoomID] ASC
)WITH (PAD_INDEX = OFF, STATISTICS_NORECOMPUTE = OFF, IGNORE_DUP_KEY = OFF, ALLOW_ROW_LOCKS = ON, ALLOW_PAGE_LOCKS = ON, OPTIMIZE_FOR_SEQUENTIAL_KEY = OFF) ON [PRIMARY]
) ON [PRIMARY]
GO
/****** Object:  Table [dbo].[StudentProfiles]    Script Date: 14/12/2026 8:47:10 PM ******/
SET ANSI_NULLS ON
GO
SET QUOTED_IDENTIFIER ON
GO
CREATE TABLE [dbo].[StudentProfiles](
	[StudentID] [bigint] IDENTITY(1,1) NOT NULL,
	[UserID] [bigint] NOT NULL,
	[UniversityID] [bigint] NULL,
	[StudentCode] [varchar](50) NULL,
	[StudentCardURL] [nvarchar](1000) NULL,
	[IsVerified] [bit] NOT NULL,
	[VerifiedByUserID] [bigint] NULL,
	[VerifiedAt] [datetime2](7) NULL,
	[CreatedAt] [datetime2](7) NOT NULL,
	[UpdatedAt] [datetime2](7) NOT NULL,
PRIMARY KEY CLUSTERED 
(
	[StudentID] ASC
)WITH (PAD_INDEX = OFF, STATISTICS_NORECOMPUTE = OFF, IGNORE_DUP_KEY = OFF, ALLOW_ROW_LOCKS = ON, ALLOW_PAGE_LOCKS = ON, OPTIMIZE_FOR_SEQUENTIAL_KEY = OFF) ON [PRIMARY],
 CONSTRAINT [UQ_StudentProfiles_UserID] UNIQUE NONCLUSTERED 
(
	[UserID] ASC
)WITH (PAD_INDEX = OFF, STATISTICS_NORECOMPUTE = OFF, IGNORE_DUP_KEY = OFF, ALLOW_ROW_LOCKS = ON, ALLOW_PAGE_LOCKS = ON, OPTIMIZE_FOR_SEQUENTIAL_KEY = OFF) ON [PRIMARY]
) ON [PRIMARY]
GO
/****** Object:  Table [dbo].[Universities]    Script Date: 14/12/2026 8:47:10 PM ******/
SET ANSI_NULLS ON
GO
SET QUOTED_IDENTIFIER ON
GO
CREATE TABLE [dbo].[Universities](
	[UniversityID] [bigint] IDENTITY(1,1) NOT NULL,
	[UniversityName] [nvarchar](255) NOT NULL,
	[ProvinceID] [int] NULL,
	[WardID] [int] NULL,
	[AddressLine] [nvarchar](500) NULL,
	[Latitude] [decimal](10, 7) NULL,
	[Longitude] [decimal](10, 7) NULL,
	[IsActive] [bit] NOT NULL,
PRIMARY KEY CLUSTERED 
(
	[UniversityID] ASC
)WITH (PAD_INDEX = OFF, STATISTICS_NORECOMPUTE = OFF, IGNORE_DUP_KEY = OFF, ALLOW_ROW_LOCKS = ON, ALLOW_PAGE_LOCKS = ON, OPTIMIZE_FOR_SEQUENTIAL_KEY = OFF) ON [PRIMARY]
) ON [PRIMARY]
GO
/****** Object:  Table [dbo].[UserDeviceTokens]    Script Date: 14/12/2026 8:47:10 PM ******/
SET ANSI_NULLS ON
GO
SET QUOTED_IDENTIFIER ON
GO
CREATE TABLE [dbo].[UserDeviceTokens](
	[DeviceTokenID] [bigint] IDENTITY(1,1) NOT NULL,
	[UserID] [bigint] NOT NULL,
	[DeviceToken] [varchar](512) NOT NULL,
	[Platform] [varchar](20) NOT NULL,
	[IsActive] [bit] NOT NULL,
	[LastSeenAt] [datetime2](7) NOT NULL,
	[CreatedAt] [datetime2](7) NOT NULL,
PRIMARY KEY CLUSTERED 
(
	[DeviceTokenID] ASC
)WITH (PAD_INDEX = OFF, STATISTICS_NORECOMPUTE = OFF, IGNORE_DUP_KEY = OFF, ALLOW_ROW_LOCKS = ON, ALLOW_PAGE_LOCKS = ON, OPTIMIZE_FOR_SEQUENTIAL_KEY = OFF) ON [PRIMARY],
 CONSTRAINT [UQ_UserDeviceTokens_DeviceToken] UNIQUE NONCLUSTERED 
(
	[DeviceToken] ASC
)WITH (PAD_INDEX = OFF, STATISTICS_NORECOMPUTE = OFF, IGNORE_DUP_KEY = OFF, ALLOW_ROW_LOCKS = ON, ALLOW_PAGE_LOCKS = ON, OPTIMIZE_FOR_SEQUENTIAL_KEY = OFF) ON [PRIMARY]
) ON [PRIMARY]
GO
/****** Object:  Table [dbo].[Users]    Script Date: 14/12/2026 8:47:10 PM ******/
SET ANSI_NULLS ON
GO
SET QUOTED_IDENTIFIER ON
GO
CREATE TABLE [dbo].[Users](
	[UserID] [bigint] IDENTITY(1,1) NOT NULL,
	[RoleID] [int] NOT NULL,
	[Email] [varchar](255) NOT NULL,
	[PasswordHash] [varchar](500) NOT NULL,
	[FullName] [nvarchar](150) NOT NULL,
	[Phone] [varchar](20) NULL,
	[AvatarURL] [nvarchar](1000) NULL,
	[Status] [varchar](20) NOT NULL,
	[EmailVerified] [bit] NOT NULL,
	[LockedReason] [nvarchar](500) NULL,
	[LockedAt] [datetime2](7) NULL,
	[LockedByUserID] [bigint] NULL,
	[LastLoginAt] [datetime2](7) NULL,
	[CreatedAt] [datetime2](7) NOT NULL,
	[UpdatedAt] [datetime2](7) NOT NULL,
	[SecurityVersion] [int] NOT NULL,
	[MustChangePassword] [bit] NOT NULL,
	[TemporaryPasswordExpiresAt] [datetime2](7) NULL,
	[PasswordResetAt] [datetime2](7) NULL,
	[PasswordResetByUserId] [bigint] NULL,
PRIMARY KEY CLUSTERED 
(
	[UserID] ASC
)WITH (PAD_INDEX = OFF, STATISTICS_NORECOMPUTE = OFF, IGNORE_DUP_KEY = OFF, ALLOW_ROW_LOCKS = ON, ALLOW_PAGE_LOCKS = ON, OPTIMIZE_FOR_SEQUENTIAL_KEY = OFF) ON [PRIMARY],
 CONSTRAINT [UQ_Users_Email] UNIQUE NONCLUSTERED 
(
	[Email] ASC
)WITH (PAD_INDEX = OFF, STATISTICS_NORECOMPUTE = OFF, IGNORE_DUP_KEY = OFF, ALLOW_ROW_LOCKS = ON, ALLOW_PAGE_LOCKS = ON, OPTIMIZE_FOR_SEQUENTIAL_KEY = OFF) ON [PRIMARY]
) ON [PRIMARY]
GO
/****** Object:  Table [dbo].[ViewingAppointmentHistories]    Script Date: 14/12/2026 8:47:10 PM ******/
SET ANSI_NULLS ON
GO
SET QUOTED_IDENTIFIER ON
GO
CREATE TABLE [dbo].[ViewingAppointmentHistories](
	[AppointmentHistoryID] [bigint] IDENTITY(1,1) NOT NULL,
	[AppointmentID] [bigint] NOT NULL,
	[ActorUserID] [bigint] NOT NULL,
	[Action] [varchar](30) NOT NULL,
	[OldStatus] [varchar](20) NULL,
	[NewStatus] [varchar](20) NOT NULL,
	[OldScheduledAt] [datetime2](7) NULL,
	[NewScheduledAt] [datetime2](7) NULL,
	[Note] [nvarchar](1000) NULL,
	[CreatedAt] [datetime2](7) NOT NULL,
PRIMARY KEY CLUSTERED 
(
	[AppointmentHistoryID] ASC
)WITH (PAD_INDEX = OFF, STATISTICS_NORECOMPUTE = OFF, IGNORE_DUP_KEY = OFF, ALLOW_ROW_LOCKS = ON, ALLOW_PAGE_LOCKS = ON, OPTIMIZE_FOR_SEQUENTIAL_KEY = OFF) ON [PRIMARY]
) ON [PRIMARY]
GO
/****** Object:  Table [dbo].[ViewingAppointments]    Script Date: 14/12/2026 8:47:10 PM ******/
SET ANSI_NULLS ON
GO
SET QUOTED_IDENTIFIER ON
GO
CREATE TABLE [dbo].[ViewingAppointments](
	[AppointmentID] [bigint] IDENTITY(1,1) NOT NULL,
	[RoomID] [bigint] NOT NULL,
	[StudentID] [bigint] NOT NULL,
	[ScheduledAt] [datetime2](7) NOT NULL,
	[Note] [nvarchar](1000) NULL,
	[Status] [varchar](20) NOT NULL,
	[LandlordNote] [nvarchar](1000) NULL,
	[RespondedAt] [datetime2](7) NULL,
	[CreatedAt] [datetime2](7) NOT NULL,
	[UpdatedAt] [datetime2](7) NOT NULL,
	[ProposedAt] [datetime2](7) NULL,
	[RowVer] [timestamp] NOT NULL,
PRIMARY KEY CLUSTERED 
(
	[AppointmentID] ASC
)WITH (PAD_INDEX = OFF, STATISTICS_NORECOMPUTE = OFF, IGNORE_DUP_KEY = OFF, ALLOW_ROW_LOCKS = ON, ALLOW_PAGE_LOCKS = ON, OPTIMIZE_FOR_SEQUENTIAL_KEY = OFF) ON [PRIMARY]
) ON [PRIMARY]
GO
/****** Object:  Table [dbo].[Wards]    Script Date: 14/12/2026 8:47:10 PM ******/
SET ANSI_NULLS ON
GO
SET QUOTED_IDENTIFIER ON
GO
CREATE TABLE [dbo].[Wards](
	[WardID] [int] IDENTITY(1,1) NOT NULL,
	[ProvinceID] [int] NOT NULL,
	[WardCode] [varchar](20) NULL,
	[WardName] [nvarchar](150) NOT NULL,
	[WardType] [varchar](20) NOT NULL,
	[IsActive] [bit] NOT NULL,
PRIMARY KEY CLUSTERED 
(
	[WardID] ASC
)WITH (PAD_INDEX = OFF, STATISTICS_NORECOMPUTE = OFF, IGNORE_DUP_KEY = OFF, ALLOW_ROW_LOCKS = ON, ALLOW_PAGE_LOCKS = ON, OPTIMIZE_FOR_SEQUENTIAL_KEY = OFF) ON [PRIMARY],
 CONSTRAINT [UQ_Wards_Province_Name] UNIQUE NONCLUSTERED 
(
	[ProvinceID] ASC,
	[WardName] ASC
)WITH (PAD_INDEX = OFF, STATISTICS_NORECOMPUTE = OFF, IGNORE_DUP_KEY = OFF, ALLOW_ROW_LOCKS = ON, ALLOW_PAGE_LOCKS = ON, OPTIMIZE_FOR_SEQUENTIAL_KEY = OFF) ON [PRIMARY],
 CONSTRAINT [UQ_Wards_Province_WardID] UNIQUE NONCLUSTERED 
(
	[ProvinceID] ASC,
	[WardID] ASC
)WITH (PAD_INDEX = OFF, STATISTICS_NORECOMPUTE = OFF, IGNORE_DUP_KEY = OFF, ALLOW_ROW_LOCKS = ON, ALLOW_PAGE_LOCKS = ON, OPTIMIZE_FOR_SEQUENTIAL_KEY = OFF) ON [PRIMARY]
) ON [PRIMARY]
GO
/****** Object:  Index [IX_Conversations_RoomID]    Script Date: 14/12/2026 8:47:10 PM ******/
CREATE NONCLUSTERED INDEX [IX_Conversations_RoomID] ON [dbo].[Conversations]
(
	[RoomID] ASC,
	[LastMessageAt] DESC
)WITH (PAD_INDEX = OFF, STATISTICS_NORECOMPUTE = OFF, SORT_IN_TEMPDB = OFF, DROP_EXISTING = OFF, ONLINE = OFF, ALLOW_ROW_LOCKS = ON, ALLOW_PAGE_LOCKS = ON, OPTIMIZE_FOR_SEQUENTIAL_KEY = OFF) ON [PRIMARY]
GO
/****** Object:  Index [IX_Conversations_StudentID]    Script Date: 14/12/2026 8:47:10 PM ******/
CREATE NONCLUSTERED INDEX [IX_Conversations_StudentID] ON [dbo].[Conversations]
(
	[StudentID] ASC,
	[LastMessageAt] DESC
)WITH (PAD_INDEX = OFF, STATISTICS_NORECOMPUTE = OFF, SORT_IN_TEMPDB = OFF, DROP_EXISTING = OFF, ONLINE = OFF, ALLOW_ROW_LOCKS = ON, ALLOW_PAGE_LOCKS = ON, OPTIMIZE_FOR_SEQUENTIAL_KEY = OFF) ON [PRIMARY]
GO
SET ANSI_PADDING ON
GO
/****** Object:  Index [UX_LandlordProfiles_IdentityNumber_NotNull]    Script Date: 14/12/2026 8:47:10 PM ******/
CREATE UNIQUE NONCLUSTERED INDEX [UX_LandlordProfiles_IdentityNumber_NotNull] ON [dbo].[LandlordProfiles]
(
	[IdentityNumber] ASC
)
WHERE ([IdentityNumber] IS NOT NULL)
WITH (PAD_INDEX = OFF, STATISTICS_NORECOMPUTE = OFF, SORT_IN_TEMPDB = OFF, IGNORE_DUP_KEY = OFF, DROP_EXISTING = OFF, ONLINE = OFF, ALLOW_ROW_LOCKS = ON, ALLOW_PAGE_LOCKS = ON, OPTIMIZE_FOR_SEQUENTIAL_KEY = OFF) ON [PRIMARY]
GO
/****** Object:  Index [IX_Messages_ConversationID_SentAt]    Script Date: 14/12/2026 8:47:10 PM ******/
CREATE NONCLUSTERED INDEX [IX_Messages_ConversationID_SentAt] ON [dbo].[Messages]
(
	[ConversationID] ASC,
	[SentAt] DESC
)WITH (PAD_INDEX = OFF, STATISTICS_NORECOMPUTE = OFF, SORT_IN_TEMPDB = OFF, DROP_EXISTING = OFF, ONLINE = OFF, ALLOW_ROW_LOCKS = ON, ALLOW_PAGE_LOCKS = ON, OPTIMIZE_FOR_SEQUENTIAL_KEY = OFF) ON [PRIMARY]
GO
/****** Object:  Index [IX_Messages_Unread]    Script Date: 14/12/2026 8:47:10 PM ******/
CREATE NONCLUSTERED INDEX [IX_Messages_Unread] ON [dbo].[Messages]
(
	[ConversationID] ASC,
	[IsRead] ASC,
	[SentAt] DESC
)WITH (PAD_INDEX = OFF, STATISTICS_NORECOMPUTE = OFF, SORT_IN_TEMPDB = OFF, DROP_EXISTING = OFF, ONLINE = OFF, ALLOW_ROW_LOCKS = ON, ALLOW_PAGE_LOCKS = ON, OPTIMIZE_FOR_SEQUENTIAL_KEY = OFF) ON [PRIMARY]
GO
/****** Object:  Index [IX_Notifications_UserID_IsRead]    Script Date: 14/12/2026 8:47:10 PM ******/
CREATE NONCLUSTERED INDEX [IX_Notifications_UserID_IsRead] ON [dbo].[Notifications]
(
	[UserID] ASC,
	[IsRead] ASC,
	[CreatedAt] DESC
)WITH (PAD_INDEX = OFF, STATISTICS_NORECOMPUTE = OFF, SORT_IN_TEMPDB = OFF, DROP_EXISTING = OFF, ONLINE = OFF, ALLOW_ROW_LOCKS = ON, ALLOW_PAGE_LOCKS = ON, OPTIMIZE_FOR_SEQUENTIAL_KEY = OFF) ON [PRIMARY]
GO
/****** Object:  Index [IX_PasswordResetTokens_ExpiresAt]    Script Date: 14/12/2026 8:47:10 PM ******/
CREATE NONCLUSTERED INDEX [IX_PasswordResetTokens_ExpiresAt] ON [dbo].[PasswordResetTokens]
(
	[ExpiresAt] ASC
)WITH (PAD_INDEX = OFF, STATISTICS_NORECOMPUTE = OFF, SORT_IN_TEMPDB = OFF, DROP_EXISTING = OFF, ONLINE = OFF, ALLOW_ROW_LOCKS = ON, ALLOW_PAGE_LOCKS = ON, OPTIMIZE_FOR_SEQUENTIAL_KEY = OFF) ON [PRIMARY]
GO
/****** Object:  Index [IX_PasswordResetTokens_UserID]    Script Date: 14/12/2026 8:47:10 PM ******/
CREATE NONCLUSTERED INDEX [IX_PasswordResetTokens_UserID] ON [dbo].[PasswordResetTokens]
(
	[UserID] ASC
)WITH (PAD_INDEX = OFF, STATISTICS_NORECOMPUTE = OFF, SORT_IN_TEMPDB = OFF, DROP_EXISTING = OFF, ONLINE = OFF, ALLOW_ROW_LOCKS = ON, ALLOW_PAGE_LOCKS = ON, OPTIMIZE_FOR_SEQUENTIAL_KEY = OFF) ON [PRIMARY]
GO
/****** Object:  Index [IX_Payments_ContractID]    Script Date: 14/12/2026 8:47:10 PM ******/
CREATE NONCLUSTERED INDEX [IX_Payments_ContractID] ON [dbo].[Payments]
(
	[ContractID] ASC,
	[CreatedAt] DESC
)WITH (PAD_INDEX = OFF, STATISTICS_NORECOMPUTE = OFF, SORT_IN_TEMPDB = OFF, DROP_EXISTING = OFF, ONLINE = OFF, ALLOW_ROW_LOCKS = ON, ALLOW_PAGE_LOCKS = ON, OPTIMIZE_FOR_SEQUENTIAL_KEY = OFF) ON [PRIMARY]
GO
/****** Object:  Index [IX_Payments_PaidAt]    Script Date: 14/12/2026 8:47:10 PM ******/
CREATE NONCLUSTERED INDEX [IX_Payments_PaidAt] ON [dbo].[Payments]
(
	[PaidAt] DESC
)WITH (PAD_INDEX = OFF, STATISTICS_NORECOMPUTE = OFF, SORT_IN_TEMPDB = OFF, DROP_EXISTING = OFF, ONLINE = OFF, ALLOW_ROW_LOCKS = ON, ALLOW_PAGE_LOCKS = ON, OPTIMIZE_FOR_SEQUENTIAL_KEY = OFF) ON [PRIMARY]
GO
SET ANSI_PADDING ON
GO
/****** Object:  Index [IX_Payments_Status_DueDate]    Script Date: 14/12/2026 8:47:10 PM ******/
CREATE NONCLUSTERED INDEX [IX_Payments_Status_DueDate] ON [dbo].[Payments]
(
	[Status] ASC,
	[DueDate] ASC
)WITH (PAD_INDEX = OFF, STATISTICS_NORECOMPUTE = OFF, SORT_IN_TEMPDB = OFF, DROP_EXISTING = OFF, ONLINE = OFF, ALLOW_ROW_LOCKS = ON, ALLOW_PAGE_LOCKS = ON, OPTIMIZE_FOR_SEQUENTIAL_KEY = OFF) ON [PRIMARY]
GO
/****** Object:  Index [IX_Properties_LandlordID]    Script Date: 14/12/2026 8:47:10 PM ******/
CREATE NONCLUSTERED INDEX [IX_Properties_LandlordID] ON [dbo].[Properties]
(
	[LandlordID] ASC
)WITH (PAD_INDEX = OFF, STATISTICS_NORECOMPUTE = OFF, SORT_IN_TEMPDB = OFF, DROP_EXISTING = OFF, ONLINE = OFF, ALLOW_ROW_LOCKS = ON, ALLOW_PAGE_LOCKS = ON, OPTIMIZE_FOR_SEQUENTIAL_KEY = OFF) ON [PRIMARY]
GO
/****** Object:  Index [IX_Properties_Location]    Script Date: 14/12/2026 8:47:10 PM ******/
CREATE NONCLUSTERED INDEX [IX_Properties_Location] ON [dbo].[Properties]
(
	[ProvinceID] ASC,
	[WardID] ASC
)WITH (PAD_INDEX = OFF, STATISTICS_NORECOMPUTE = OFF, SORT_IN_TEMPDB = OFF, DROP_EXISTING = OFF, ONLINE = OFF, ALLOW_ROW_LOCKS = ON, ALLOW_PAGE_LOCKS = ON, OPTIMIZE_FOR_SEQUENTIAL_KEY = OFF) ON [PRIMARY]
GO
/****** Object:  Index [IX_Properties_PropertyTypeID]    Script Date: 14/12/2026 8:47:10 PM ******/
CREATE NONCLUSTERED INDEX [IX_Properties_PropertyTypeID] ON [dbo].[Properties]
(
	[PropertyTypeID] ASC
)WITH (PAD_INDEX = OFF, STATISTICS_NORECOMPUTE = OFF, SORT_IN_TEMPDB = OFF, DROP_EXISTING = OFF, ONLINE = OFF, ALLOW_ROW_LOCKS = ON, ALLOW_PAGE_LOCKS = ON, OPTIMIZE_FOR_SEQUENTIAL_KEY = OFF) ON [PRIMARY]
GO
SET ANSI_PADDING ON
GO
/****** Object:  Index [IX_Properties_Status]    Script Date: 14/12/2026 8:47:10 PM ******/
CREATE NONCLUSTERED INDEX [IX_Properties_Status] ON [dbo].[Properties]
(
	[Status] ASC
)WITH (PAD_INDEX = OFF, STATISTICS_NORECOMPUTE = OFF, SORT_IN_TEMPDB = OFF, DROP_EXISTING = OFF, ONLINE = OFF, ALLOW_ROW_LOCKS = ON, ALLOW_PAGE_LOCKS = ON, OPTIMIZE_FOR_SEQUENTIAL_KEY = OFF) ON [PRIMARY]
GO
SET ANSI_PADDING ON
GO
/****** Object:  Index [UX_Provinces_Code_NotNull]    Script Date: 14/12/2026 8:47:10 PM ******/
CREATE UNIQUE NONCLUSTERED INDEX [UX_Provinces_Code_NotNull] ON [dbo].[Provinces]
(
	[ProvinceCode] ASC
)
WHERE ([ProvinceCode] IS NOT NULL)
WITH (PAD_INDEX = OFF, STATISTICS_NORECOMPUTE = OFF, SORT_IN_TEMPDB = OFF, IGNORE_DUP_KEY = OFF, DROP_EXISTING = OFF, ONLINE = OFF, ALLOW_ROW_LOCKS = ON, ALLOW_PAGE_LOCKS = ON, OPTIMIZE_FOR_SEQUENTIAL_KEY = OFF) ON [PRIMARY]
GO
/****** Object:  Index [IX_RefreshTokens_ExpiresAt]    Script Date: 14/12/2026 8:47:10 PM ******/
CREATE NONCLUSTERED INDEX [IX_RefreshTokens_ExpiresAt] ON [dbo].[RefreshTokens]
(
	[ExpiresAt] ASC
)WITH (PAD_INDEX = OFF, STATISTICS_NORECOMPUTE = OFF, SORT_IN_TEMPDB = OFF, DROP_EXISTING = OFF, ONLINE = OFF, ALLOW_ROW_LOCKS = ON, ALLOW_PAGE_LOCKS = ON, OPTIMIZE_FOR_SEQUENTIAL_KEY = OFF) ON [PRIMARY]
GO
/****** Object:  Index [IX_RefreshTokens_UserID]    Script Date: 14/12/2026 8:47:10 PM ******/
CREATE NONCLUSTERED INDEX [IX_RefreshTokens_UserID] ON [dbo].[RefreshTokens]
(
	[UserID] ASC
)WITH (PAD_INDEX = OFF, STATISTICS_NORECOMPUTE = OFF, SORT_IN_TEMPDB = OFF, DROP_EXISTING = OFF, ONLINE = OFF, ALLOW_ROW_LOCKS = ON, ALLOW_PAGE_LOCKS = ON, OPTIMIZE_FOR_SEQUENTIAL_KEY = OFF) ON [PRIMARY]
GO
/****** Object:  Index [IX_RefreshTokens_UserID_SessionId]    Script Date: 14/12/2026 8:47:10 PM ******/
CREATE NONCLUSTERED INDEX [IX_RefreshTokens_UserID_SessionId] ON [dbo].[RefreshTokens]
(
	[UserID] ASC,
	[SessionId] ASC
)
INCLUDE([RevokedAt]) WITH (PAD_INDEX = OFF, STATISTICS_NORECOMPUTE = OFF, SORT_IN_TEMPDB = OFF, DROP_EXISTING = OFF, ONLINE = OFF, ALLOW_ROW_LOCKS = ON, ALLOW_PAGE_LOCKS = ON, OPTIMIZE_FOR_SEQUENTIAL_KEY = OFF) ON [PRIMARY]
GO
SET ANSI_PADDING ON
GO
/****** Object:  Index [IX_RentalContracts_RoomID]    Script Date: 14/12/2026 8:47:10 PM ******/
CREATE NONCLUSTERED INDEX [IX_RentalContracts_RoomID] ON [dbo].[RentalContracts]
(
	[RoomID] ASC,
	[Status] ASC
)WITH (PAD_INDEX = OFF, STATISTICS_NORECOMPUTE = OFF, SORT_IN_TEMPDB = OFF, DROP_EXISTING = OFF, ONLINE = OFF, ALLOW_ROW_LOCKS = ON, ALLOW_PAGE_LOCKS = ON, OPTIMIZE_FOR_SEQUENTIAL_KEY = OFF) ON [PRIMARY]
GO
SET ANSI_PADDING ON
GO
/****** Object:  Index [IX_RentalContracts_Status_Dates]    Script Date: 14/12/2026 8:47:10 PM ******/
CREATE NONCLUSTERED INDEX [IX_RentalContracts_Status_Dates] ON [dbo].[RentalContracts]
(
	[Status] ASC,
	[StartDate] ASC,
	[EndDate] ASC
)WITH (PAD_INDEX = OFF, STATISTICS_NORECOMPUTE = OFF, SORT_IN_TEMPDB = OFF, DROP_EXISTING = OFF, ONLINE = OFF, ALLOW_ROW_LOCKS = ON, ALLOW_PAGE_LOCKS = ON, OPTIMIZE_FOR_SEQUENTIAL_KEY = OFF) ON [PRIMARY]
GO
/****** Object:  Index [UX_RentalContracts_OneActivePerRoom]    Script Date: 14/12/2026 8:47:10 PM ******/
CREATE UNIQUE NONCLUSTERED INDEX [UX_RentalContracts_OneActivePerRoom] ON [dbo].[RentalContracts]
(
	[RoomID] ASC
)
WHERE ([Status]='ACTIVE')
WITH (PAD_INDEX = OFF, STATISTICS_NORECOMPUTE = OFF, SORT_IN_TEMPDB = OFF, IGNORE_DUP_KEY = OFF, DROP_EXISTING = OFF, ONLINE = OFF, ALLOW_ROW_LOCKS = ON, ALLOW_PAGE_LOCKS = ON, OPTIMIZE_FOR_SEQUENTIAL_KEY = OFF) ON [PRIMARY]
GO
SET ANSI_PADDING ON
GO
/****** Object:  Index [IX_RentalRequests_RoomID_Status]    Script Date: 14/12/2026 8:47:10 PM ******/
CREATE NONCLUSTERED INDEX [IX_RentalRequests_RoomID_Status] ON [dbo].[RentalRequests]
(
	[RoomID] ASC,
	[Status] ASC
)WITH (PAD_INDEX = OFF, STATISTICS_NORECOMPUTE = OFF, SORT_IN_TEMPDB = OFF, DROP_EXISTING = OFF, ONLINE = OFF, ALLOW_ROW_LOCKS = ON, ALLOW_PAGE_LOCKS = ON, OPTIMIZE_FOR_SEQUENTIAL_KEY = OFF) ON [PRIMARY]
GO
SET ANSI_PADDING ON
GO
/****** Object:  Index [IX_RentalRequests_Status_CreatedAt]    Script Date: 14/12/2026 8:47:10 PM ******/
CREATE NONCLUSTERED INDEX [IX_RentalRequests_Status_CreatedAt] ON [dbo].[RentalRequests]
(
	[Status] ASC,
	[CreatedAt] DESC
)WITH (PAD_INDEX = OFF, STATISTICS_NORECOMPUTE = OFF, SORT_IN_TEMPDB = OFF, DROP_EXISTING = OFF, ONLINE = OFF, ALLOW_ROW_LOCKS = ON, ALLOW_PAGE_LOCKS = ON, OPTIMIZE_FOR_SEQUENTIAL_KEY = OFF) ON [PRIMARY]
GO
/****** Object:  Index [IX_RentalRequests_StudentID]    Script Date: 14/12/2026 8:47:10 PM ******/
CREATE NONCLUSTERED INDEX [IX_RentalRequests_StudentID] ON [dbo].[RentalRequests]
(
	[StudentID] ASC,
	[CreatedAt] DESC
)WITH (PAD_INDEX = OFF, STATISTICS_NORECOMPUTE = OFF, SORT_IN_TEMPDB = OFF, DROP_EXISTING = OFF, ONLINE = OFF, ALLOW_ROW_LOCKS = ON, ALLOW_PAGE_LOCKS = ON, OPTIMIZE_FOR_SEQUENTIAL_KEY = OFF) ON [PRIMARY]
GO
/****** Object:  Index [UX_RentalRequests_Student_Room_Pending]    Script Date: 14/12/2026 8:47:10 PM ******/
CREATE UNIQUE NONCLUSTERED INDEX [UX_RentalRequests_Student_Room_Pending] ON [dbo].[RentalRequests]
(
	[StudentID] ASC,
	[RoomID] ASC
)
WHERE ([Status]='PENDING')
WITH (PAD_INDEX = OFF, STATISTICS_NORECOMPUTE = OFF, SORT_IN_TEMPDB = OFF, IGNORE_DUP_KEY = OFF, DROP_EXISTING = OFF, ONLINE = OFF, ALLOW_ROW_LOCKS = ON, ALLOW_PAGE_LOCKS = ON, OPTIMIZE_FOR_SEQUENTIAL_KEY = OFF) ON [PRIMARY]
GO
/****** Object:  Index [IX_Reports_ReporterUserID]    Script Date: 14/12/2026 8:47:10 PM ******/
CREATE NONCLUSTERED INDEX [IX_Reports_ReporterUserID] ON [dbo].[Reports]
(
	[ReporterUserID] ASC,
	[CreatedAt] DESC
)WITH (PAD_INDEX = OFF, STATISTICS_NORECOMPUTE = OFF, SORT_IN_TEMPDB = OFF, DROP_EXISTING = OFF, ONLINE = OFF, ALLOW_ROW_LOCKS = ON, ALLOW_PAGE_LOCKS = ON, OPTIMIZE_FOR_SEQUENTIAL_KEY = OFF) ON [PRIMARY]
GO
SET ANSI_PADDING ON
GO
/****** Object:  Index [IX_Reports_RoomID_Status]    Script Date: 14/12/2026 8:47:10 PM ******/
CREATE NONCLUSTERED INDEX [IX_Reports_RoomID_Status] ON [dbo].[Reports]
(
	[RoomID] ASC,
	[Status] ASC
)WITH (PAD_INDEX = OFF, STATISTICS_NORECOMPUTE = OFF, SORT_IN_TEMPDB = OFF, DROP_EXISTING = OFF, ONLINE = OFF, ALLOW_ROW_LOCKS = ON, ALLOW_PAGE_LOCKS = ON, OPTIMIZE_FOR_SEQUENTIAL_KEY = OFF) ON [PRIMARY]
GO
SET ANSI_PADDING ON
GO
/****** Object:  Index [IX_Reports_Status_CreatedAt]    Script Date: 14/12/2026 8:47:10 PM ******/
CREATE NONCLUSTERED INDEX [IX_Reports_Status_CreatedAt] ON [dbo].[Reports]
(
	[Status] ASC,
	[CreatedAt] DESC
)WITH (PAD_INDEX = OFF, STATISTICS_NORECOMPUTE = OFF, SORT_IN_TEMPDB = OFF, DROP_EXISTING = OFF, ONLINE = OFF, ALLOW_ROW_LOCKS = ON, ALLOW_PAGE_LOCKS = ON, OPTIMIZE_FOR_SEQUENTIAL_KEY = OFF) ON [PRIMARY]
GO
/****** Object:  Index [UX_Reports_Reporter_Room_Open]    Script Date: 14/12/2026 8:47:10 PM ******/
CREATE UNIQUE NONCLUSTERED INDEX [UX_Reports_Reporter_Room_Open] ON [dbo].[Reports]
(
	[ReporterUserID] ASC,
	[RoomID] ASC
)
WHERE ([Status]='OPEN')
WITH (PAD_INDEX = OFF, STATISTICS_NORECOMPUTE = OFF, SORT_IN_TEMPDB = OFF, IGNORE_DUP_KEY = OFF, DROP_EXISTING = OFF, ONLINE = OFF, ALLOW_ROW_LOCKS = ON, ALLOW_PAGE_LOCKS = ON, OPTIMIZE_FOR_SEQUENTIAL_KEY = OFF) ON [PRIMARY]
GO
/****** Object:  Index [IX_Reviews_Rating]    Script Date: 14/12/2026 8:47:10 PM ******/
CREATE NONCLUSTERED INDEX [IX_Reviews_Rating] ON [dbo].[Reviews]
(
	[Rating] ASC
)WITH (PAD_INDEX = OFF, STATISTICS_NORECOMPUTE = OFF, SORT_IN_TEMPDB = OFF, DROP_EXISTING = OFF, ONLINE = OFF, ALLOW_ROW_LOCKS = ON, ALLOW_PAGE_LOCKS = ON, OPTIMIZE_FOR_SEQUENTIAL_KEY = OFF) ON [PRIMARY]
GO
SET ANSI_PADDING ON
GO
/****** Object:  Index [IX_Reviews_Status_CreatedAt]    Script Date: 14/12/2026 8:47:10 PM ******/
CREATE NONCLUSTERED INDEX [IX_Reviews_Status_CreatedAt] ON [dbo].[Reviews]
(
	[Status] ASC,
	[CreatedAt] DESC
)WITH (PAD_INDEX = OFF, STATISTICS_NORECOMPUTE = OFF, SORT_IN_TEMPDB = OFF, DROP_EXISTING = OFF, ONLINE = OFF, ALLOW_ROW_LOCKS = ON, ALLOW_PAGE_LOCKS = ON, OPTIMIZE_FOR_SEQUENTIAL_KEY = OFF) ON [PRIMARY]
GO
/****** Object:  Index [IX_RoomAmenities_AmenityID]    Script Date: 14/12/2026 8:47:10 PM ******/
CREATE NONCLUSTERED INDEX [IX_RoomAmenities_AmenityID] ON [dbo].[RoomAmenities]
(
	[AmenityID] ASC,
	[RoomID] ASC
)WITH (PAD_INDEX = OFF, STATISTICS_NORECOMPUTE = OFF, SORT_IN_TEMPDB = OFF, DROP_EXISTING = OFF, ONLINE = OFF, ALLOW_ROW_LOCKS = ON, ALLOW_PAGE_LOCKS = ON, OPTIMIZE_FOR_SEQUENTIAL_KEY = OFF) ON [PRIMARY]
GO
/****** Object:  Index [IX_RoomImages_RoomID]    Script Date: 14/12/2026 8:47:10 PM ******/
CREATE NONCLUSTERED INDEX [IX_RoomImages_RoomID] ON [dbo].[RoomImages]
(
	[RoomID] ASC,
	[SortOrder] ASC
)WITH (PAD_INDEX = OFF, STATISTICS_NORECOMPUTE = OFF, SORT_IN_TEMPDB = OFF, DROP_EXISTING = OFF, ONLINE = OFF, ALLOW_ROW_LOCKS = ON, ALLOW_PAGE_LOCKS = ON, OPTIMIZE_FOR_SEQUENTIAL_KEY = OFF) ON [PRIMARY]
GO
/****** Object:  Index [UX_RoomImages_OnePrimaryPerRoom]    Script Date: 14/12/2026 8:47:10 PM ******/
CREATE UNIQUE NONCLUSTERED INDEX [UX_RoomImages_OnePrimaryPerRoom] ON [dbo].[RoomImages]
(
	[RoomID] ASC,
	[IsPrimary] ASC
)
WHERE ([IsPrimary]=(1))
WITH (PAD_INDEX = OFF, STATISTICS_NORECOMPUTE = OFF, SORT_IN_TEMPDB = OFF, IGNORE_DUP_KEY = OFF, DROP_EXISTING = OFF, ONLINE = OFF, ALLOW_ROW_LOCKS = ON, ALLOW_PAGE_LOCKS = ON, OPTIMIZE_FOR_SEQUENTIAL_KEY = OFF) ON [PRIMARY]
GO
SET ANSI_PADDING ON
GO
/****** Object:  Index [UX_RoomImages_PublicId_NotNull]    Script Date: 14/12/2026 8:47:10 PM ******/
CREATE UNIQUE NONCLUSTERED INDEX [UX_RoomImages_PublicId_NotNull] ON [dbo].[RoomImages]
(
	[PublicId] ASC
)
WHERE ([PublicId] IS NOT NULL)
WITH (PAD_INDEX = OFF, STATISTICS_NORECOMPUTE = OFF, SORT_IN_TEMPDB = OFF, IGNORE_DUP_KEY = OFF, DROP_EXISTING = OFF, ONLINE = OFF, ALLOW_ROW_LOCKS = ON, ALLOW_PAGE_LOCKS = ON, OPTIMIZE_FOR_SEQUENTIAL_KEY = OFF) ON [PRIMARY]
GO
/****** Object:  Index [IX_Rooms_AvailableFrom]    Script Date: 14/12/2026 8:47:10 PM ******/
CREATE NONCLUSTERED INDEX [IX_Rooms_AvailableFrom] ON [dbo].[Rooms]
(
	[AvailableFrom] ASC
)WITH (PAD_INDEX = OFF, STATISTICS_NORECOMPUTE = OFF, SORT_IN_TEMPDB = OFF, DROP_EXISTING = OFF, ONLINE = OFF, ALLOW_ROW_LOCKS = ON, ALLOW_PAGE_LOCKS = ON, OPTIMIZE_FOR_SEQUENTIAL_KEY = OFF) ON [PRIMARY]
GO
/****** Object:  Index [IX_Rooms_CreatedAt]    Script Date: 14/12/2026 8:47:10 PM ******/
CREATE NONCLUSTERED INDEX [IX_Rooms_CreatedAt] ON [dbo].[Rooms]
(
	[CreatedAt] DESC
)WITH (PAD_INDEX = OFF, STATISTICS_NORECOMPUTE = OFF, SORT_IN_TEMPDB = OFF, DROP_EXISTING = OFF, ONLINE = OFF, ALLOW_ROW_LOCKS = ON, ALLOW_PAGE_LOCKS = ON, OPTIMIZE_FOR_SEQUENTIAL_KEY = OFF) ON [PRIMARY]
GO
/****** Object:  Index [IX_Rooms_PropertyID]    Script Date: 14/12/2026 8:47:10 PM ******/
CREATE NONCLUSTERED INDEX [IX_Rooms_PropertyID] ON [dbo].[Rooms]
(
	[PropertyID] ASC
)WITH (PAD_INDEX = OFF, STATISTICS_NORECOMPUTE = OFF, SORT_IN_TEMPDB = OFF, DROP_EXISTING = OFF, ONLINE = OFF, ALLOW_ROW_LOCKS = ON, ALLOW_PAGE_LOCKS = ON, OPTIMIZE_FOR_SEQUENTIAL_KEY = OFF) ON [PRIMARY]
GO
SET ANSI_PADDING ON
GO
/****** Object:  Index [IX_Rooms_ReviewStatus]    Script Date: 14/12/2026 8:47:10 PM ******/
CREATE NONCLUSTERED INDEX [IX_Rooms_ReviewStatus] ON [dbo].[Rooms]
(
	[ListingStatus] ASC,
	[CreatedAt] DESC
)WITH (PAD_INDEX = OFF, STATISTICS_NORECOMPUTE = OFF, SORT_IN_TEMPDB = OFF, DROP_EXISTING = OFF, ONLINE = OFF, ALLOW_ROW_LOCKS = ON, ALLOW_PAGE_LOCKS = ON, OPTIMIZE_FOR_SEQUENTIAL_KEY = OFF) ON [PRIMARY]
GO
SET ANSI_PADDING ON
GO
/****** Object:  Index [IX_Rooms_Search]    Script Date: 14/12/2026 8:47:10 PM ******/
CREATE NONCLUSTERED INDEX [IX_Rooms_Search] ON [dbo].[Rooms]
(
	[ListingStatus] ASC,
	[AvailabilityStatus] ASC,
	[RentPrice] ASC,
	[AreaM2] ASC
)WITH (PAD_INDEX = OFF, STATISTICS_NORECOMPUTE = OFF, SORT_IN_TEMPDB = OFF, DROP_EXISTING = OFF, ONLINE = OFF, ALLOW_ROW_LOCKS = ON, ALLOW_PAGE_LOCKS = ON, OPTIMIZE_FOR_SEQUENTIAL_KEY = OFF) ON [PRIMARY]
GO
SET ANSI_PADDING ON
GO
/****** Object:  Index [UX_Rooms_Property_RoomNumber]    Script Date: 14/12/2026 8:47:10 PM ******/
CREATE UNIQUE NONCLUSTERED INDEX [UX_Rooms_Property_RoomNumber] ON [dbo].[Rooms]
(
	[PropertyID] ASC,
	[RoomNumber] ASC
)
WHERE ([RoomNumber] IS NOT NULL)
WITH (PAD_INDEX = OFF, STATISTICS_NORECOMPUTE = OFF, SORT_IN_TEMPDB = OFF, IGNORE_DUP_KEY = OFF, DROP_EXISTING = OFF, ONLINE = OFF, ALLOW_ROW_LOCKS = ON, ALLOW_PAGE_LOCKS = ON, OPTIMIZE_FOR_SEQUENTIAL_KEY = OFF) ON [PRIMARY]
GO
/****** Object:  Index [IX_RoomViewHistories_RoomID]    Script Date: 14/12/2026 8:47:10 PM ******/
CREATE NONCLUSTERED INDEX [IX_RoomViewHistories_RoomID] ON [dbo].[RoomViewHistories]
(
	[RoomID] ASC
)WITH (PAD_INDEX = OFF, STATISTICS_NORECOMPUTE = OFF, SORT_IN_TEMPDB = OFF, DROP_EXISTING = OFF, ONLINE = OFF, ALLOW_ROW_LOCKS = ON, ALLOW_PAGE_LOCKS = ON, OPTIMIZE_FOR_SEQUENTIAL_KEY = OFF) ON [PRIMARY]
GO
/****** Object:  Index [IX_RoomViewHistories_Student_LastViewedAt]    Script Date: 14/12/2026 8:47:10 PM ******/
CREATE NONCLUSTERED INDEX [IX_RoomViewHistories_Student_LastViewedAt] ON [dbo].[RoomViewHistories]
(
	[StudentID] ASC,
	[LastViewedAt] DESC
)WITH (PAD_INDEX = OFF, STATISTICS_NORECOMPUTE = OFF, SORT_IN_TEMPDB = OFF, DROP_EXISTING = OFF, ONLINE = OFF, ALLOW_ROW_LOCKS = ON, ALLOW_PAGE_LOCKS = ON, OPTIMIZE_FOR_SEQUENTIAL_KEY = OFF) ON [PRIMARY]
GO
/****** Object:  Index [IX_SavedRooms_RoomID]    Script Date: 14/12/2026 8:47:10 PM ******/
CREATE NONCLUSTERED INDEX [IX_SavedRooms_RoomID] ON [dbo].[SavedRooms]
(
	[RoomID] ASC
)WITH (PAD_INDEX = OFF, STATISTICS_NORECOMPUTE = OFF, SORT_IN_TEMPDB = OFF, DROP_EXISTING = OFF, ONLINE = OFF, ALLOW_ROW_LOCKS = ON, ALLOW_PAGE_LOCKS = ON, OPTIMIZE_FOR_SEQUENTIAL_KEY = OFF) ON [PRIMARY]
GO
/****** Object:  Index [IX_SavedRooms_Student_SavedAt]    Script Date: 14/12/2026 8:47:10 PM ******/
CREATE NONCLUSTERED INDEX [IX_SavedRooms_Student_SavedAt] ON [dbo].[SavedRooms]
(
	[StudentID] ASC,
	[SavedAt] DESC
)WITH (PAD_INDEX = OFF, STATISTICS_NORECOMPUTE = OFF, SORT_IN_TEMPDB = OFF, DROP_EXISTING = OFF, ONLINE = OFF, ALLOW_ROW_LOCKS = ON, ALLOW_PAGE_LOCKS = ON, OPTIMIZE_FOR_SEQUENTIAL_KEY = OFF) ON [PRIMARY]
GO
/****** Object:  Index [IX_StudentProfiles_UniversityID]    Script Date: 14/12/2026 8:47:10 PM ******/
CREATE NONCLUSTERED INDEX [IX_StudentProfiles_UniversityID] ON [dbo].[StudentProfiles]
(
	[UniversityID] ASC
)WITH (PAD_INDEX = OFF, STATISTICS_NORECOMPUTE = OFF, SORT_IN_TEMPDB = OFF, DROP_EXISTING = OFF, ONLINE = OFF, ALLOW_ROW_LOCKS = ON, ALLOW_PAGE_LOCKS = ON, OPTIMIZE_FOR_SEQUENTIAL_KEY = OFF) ON [PRIMARY]
GO
SET ANSI_PADDING ON
GO
/****** Object:  Index [UX_StudentProfiles_University_StudentCode]    Script Date: 14/12/2026 8:47:10 PM ******/
CREATE UNIQUE NONCLUSTERED INDEX [UX_StudentProfiles_University_StudentCode] ON [dbo].[StudentProfiles]
(
	[UniversityID] ASC,
	[StudentCode] ASC
)
WHERE ([UniversityID] IS NOT NULL AND [StudentCode] IS NOT NULL)
WITH (PAD_INDEX = OFF, STATISTICS_NORECOMPUTE = OFF, SORT_IN_TEMPDB = OFF, IGNORE_DUP_KEY = OFF, DROP_EXISTING = OFF, ONLINE = OFF, ALLOW_ROW_LOCKS = ON, ALLOW_PAGE_LOCKS = ON, OPTIMIZE_FOR_SEQUENTIAL_KEY = OFF) ON [PRIMARY]
GO
/****** Object:  Index [IX_Universities_Location]    Script Date: 14/12/2026 8:47:10 PM ******/
CREATE NONCLUSTERED INDEX [IX_Universities_Location] ON [dbo].[Universities]
(
	[ProvinceID] ASC,
	[WardID] ASC
)WITH (PAD_INDEX = OFF, STATISTICS_NORECOMPUTE = OFF, SORT_IN_TEMPDB = OFF, DROP_EXISTING = OFF, ONLINE = OFF, ALLOW_ROW_LOCKS = ON, ALLOW_PAGE_LOCKS = ON, OPTIMIZE_FOR_SEQUENTIAL_KEY = OFF) ON [PRIMARY]
GO
SET ANSI_PADDING ON
GO
/****** Object:  Index [IX_Universities_Name]    Script Date: 14/12/2026 8:47:10 PM ******/
CREATE NONCLUSTERED INDEX [IX_Universities_Name] ON [dbo].[Universities]
(
	[UniversityName] ASC
)WITH (PAD_INDEX = OFF, STATISTICS_NORECOMPUTE = OFF, SORT_IN_TEMPDB = OFF, DROP_EXISTING = OFF, ONLINE = OFF, ALLOW_ROW_LOCKS = ON, ALLOW_PAGE_LOCKS = ON, OPTIMIZE_FOR_SEQUENTIAL_KEY = OFF) ON [PRIMARY]
GO
/****** Object:  Index [IX_UserDeviceTokens_UserID]    Script Date: 14/12/2026 8:47:10 PM ******/
CREATE NONCLUSTERED INDEX [IX_UserDeviceTokens_UserID] ON [dbo].[UserDeviceTokens]
(
	[UserID] ASC,
	[IsActive] ASC
)WITH (PAD_INDEX = OFF, STATISTICS_NORECOMPUTE = OFF, SORT_IN_TEMPDB = OFF, DROP_EXISTING = OFF, ONLINE = OFF, ALLOW_ROW_LOCKS = ON, ALLOW_PAGE_LOCKS = ON, OPTIMIZE_FOR_SEQUENTIAL_KEY = OFF) ON [PRIMARY]
GO
/****** Object:  Index [IX_Users_CreatedAt]    Script Date: 14/12/2026 8:47:10 PM ******/
CREATE NONCLUSTERED INDEX [IX_Users_CreatedAt] ON [dbo].[Users]
(
	[CreatedAt] DESC
)WITH (PAD_INDEX = OFF, STATISTICS_NORECOMPUTE = OFF, SORT_IN_TEMPDB = OFF, DROP_EXISTING = OFF, ONLINE = OFF, ALLOW_ROW_LOCKS = ON, ALLOW_PAGE_LOCKS = ON, OPTIMIZE_FOR_SEQUENTIAL_KEY = OFF) ON [PRIMARY]
GO
/****** Object:  Index [IX_Users_RoleID]    Script Date: 14/12/2026 8:47:10 PM ******/
CREATE NONCLUSTERED INDEX [IX_Users_RoleID] ON [dbo].[Users]
(
	[RoleID] ASC
)WITH (PAD_INDEX = OFF, STATISTICS_NORECOMPUTE = OFF, SORT_IN_TEMPDB = OFF, DROP_EXISTING = OFF, ONLINE = OFF, ALLOW_ROW_LOCKS = ON, ALLOW_PAGE_LOCKS = ON, OPTIMIZE_FOR_SEQUENTIAL_KEY = OFF) ON [PRIMARY]
GO
SET ANSI_PADDING ON
GO
/****** Object:  Index [IX_Users_Status]    Script Date: 14/12/2026 8:47:10 PM ******/
CREATE NONCLUSTERED INDEX [IX_Users_Status] ON [dbo].[Users]
(
	[Status] ASC
)WITH (PAD_INDEX = OFF, STATISTICS_NORECOMPUTE = OFF, SORT_IN_TEMPDB = OFF, DROP_EXISTING = OFF, ONLINE = OFF, ALLOW_ROW_LOCKS = ON, ALLOW_PAGE_LOCKS = ON, OPTIMIZE_FOR_SEQUENTIAL_KEY = OFF) ON [PRIMARY]
GO
SET ANSI_PADDING ON
GO
/****** Object:  Index [UX_Users_Phone_NotNull]    Script Date: 14/12/2026 8:47:10 PM ******/
CREATE UNIQUE NONCLUSTERED INDEX [UX_Users_Phone_NotNull] ON [dbo].[Users]
(
	[Phone] ASC
)
WHERE ([Phone] IS NOT NULL)
WITH (PAD_INDEX = OFF, STATISTICS_NORECOMPUTE = OFF, SORT_IN_TEMPDB = OFF, IGNORE_DUP_KEY = OFF, DROP_EXISTING = OFF, ONLINE = OFF, ALLOW_ROW_LOCKS = ON, ALLOW_PAGE_LOCKS = ON, OPTIMIZE_FOR_SEQUENTIAL_KEY = OFF) ON [PRIMARY]
GO
/****** Object:  Index [IX_ViewingAppointmentHistories_Appointment]    Script Date: 14/12/2026 8:47:10 PM ******/
CREATE NONCLUSTERED INDEX [IX_ViewingAppointmentHistories_Appointment] ON [dbo].[ViewingAppointmentHistories]
(
	[AppointmentID] ASC,
	[CreatedAt] DESC
)WITH (PAD_INDEX = OFF, STATISTICS_NORECOMPUTE = OFF, SORT_IN_TEMPDB = OFF, DROP_EXISTING = OFF, ONLINE = OFF, ALLOW_ROW_LOCKS = ON, ALLOW_PAGE_LOCKS = ON, OPTIMIZE_FOR_SEQUENTIAL_KEY = OFF) ON [PRIMARY]
GO
SET ANSI_PADDING ON
GO
/****** Object:  Index [IX_ViewingAppointments_RoomID_Status]    Script Date: 14/12/2026 8:47:10 PM ******/
CREATE NONCLUSTERED INDEX [IX_ViewingAppointments_RoomID_Status] ON [dbo].[ViewingAppointments]
(
	[RoomID] ASC,
	[Status] ASC
)WITH (PAD_INDEX = OFF, STATISTICS_NORECOMPUTE = OFF, SORT_IN_TEMPDB = OFF, DROP_EXISTING = OFF, ONLINE = OFF, ALLOW_ROW_LOCKS = ON, ALLOW_PAGE_LOCKS = ON, OPTIMIZE_FOR_SEQUENTIAL_KEY = OFF) ON [PRIMARY]
GO
/****** Object:  Index [IX_ViewingAppointments_ScheduledAt]    Script Date: 14/12/2026 8:47:10 PM ******/
CREATE NONCLUSTERED INDEX [IX_ViewingAppointments_ScheduledAt] ON [dbo].[ViewingAppointments]
(
	[ScheduledAt] ASC
)WITH (PAD_INDEX = OFF, STATISTICS_NORECOMPUTE = OFF, SORT_IN_TEMPDB = OFF, DROP_EXISTING = OFF, ONLINE = OFF, ALLOW_ROW_LOCKS = ON, ALLOW_PAGE_LOCKS = ON, OPTIMIZE_FOR_SEQUENTIAL_KEY = OFF) ON [PRIMARY]
GO
/****** Object:  Index [IX_ViewingAppointments_StudentID]    Script Date: 14/12/2026 8:47:10 PM ******/
CREATE NONCLUSTERED INDEX [IX_ViewingAppointments_StudentID] ON [dbo].[ViewingAppointments]
(
	[StudentID] ASC,
	[CreatedAt] DESC
)WITH (PAD_INDEX = OFF, STATISTICS_NORECOMPUTE = OFF, SORT_IN_TEMPDB = OFF, DROP_EXISTING = OFF, ONLINE = OFF, ALLOW_ROW_LOCKS = ON, ALLOW_PAGE_LOCKS = ON, OPTIMIZE_FOR_SEQUENTIAL_KEY = OFF) ON [PRIMARY]
GO
SET ANSI_PADDING ON
GO
/****** Object:  Index [IX_Wards_ProvinceID]    Script Date: 14/12/2026 8:47:10 PM ******/
CREATE NONCLUSTERED INDEX [IX_Wards_ProvinceID] ON [dbo].[Wards]
(
	[ProvinceID] ASC,
	[WardName] ASC
)WITH (PAD_INDEX = OFF, STATISTICS_NORECOMPUTE = OFF, SORT_IN_TEMPDB = OFF, DROP_EXISTING = OFF, ONLINE = OFF, ALLOW_ROW_LOCKS = ON, ALLOW_PAGE_LOCKS = ON, OPTIMIZE_FOR_SEQUENTIAL_KEY = OFF) ON [PRIMARY]
GO
SET ANSI_PADDING ON
GO
/****** Object:  Index [UX_Wards_Code_NotNull]    Script Date: 14/12/2026 8:47:10 PM ******/
CREATE UNIQUE NONCLUSTERED INDEX [UX_Wards_Code_NotNull] ON [dbo].[Wards]
(
	[WardCode] ASC
)
WHERE ([WardCode] IS NOT NULL)
WITH (PAD_INDEX = OFF, STATISTICS_NORECOMPUTE = OFF, SORT_IN_TEMPDB = OFF, IGNORE_DUP_KEY = OFF, DROP_EXISTING = OFF, ONLINE = OFF, ALLOW_ROW_LOCKS = ON, ALLOW_PAGE_LOCKS = ON, OPTIMIZE_FOR_SEQUENTIAL_KEY = OFF) ON [PRIMARY]
GO
ALTER TABLE [dbo].[Amenities] ADD  CONSTRAINT [DF_Amenities_IsActive]  DEFAULT ((1)) FOR [IsActive]
GO
ALTER TABLE [dbo].[Conversations] ADD  CONSTRAINT [DF_Conversations_CreatedAt]  DEFAULT (sysutcdatetime()) FOR [CreatedAt]
GO
ALTER TABLE [dbo].[LandlordProfiles] ADD  CONSTRAINT [DF_LandlordProfiles_IsVerified]  DEFAULT ((0)) FOR [IsVerified]
GO
ALTER TABLE [dbo].[LandlordProfiles] ADD  CONSTRAINT [DF_LandlordProfiles_CreatedAt]  DEFAULT (sysutcdatetime()) FOR [CreatedAt]
GO
ALTER TABLE [dbo].[LandlordProfiles] ADD  CONSTRAINT [DF_LandlordProfiles_UpdatedAt]  DEFAULT (sysutcdatetime()) FOR [UpdatedAt]
GO
ALTER TABLE [dbo].[LandlordProfiles] ADD  CONSTRAINT [DF_LandlordProfiles_AllowPhoneContact]  DEFAULT ((0)) FOR [AllowPhoneContact]
GO
ALTER TABLE [dbo].[Messages] ADD  CONSTRAINT [DF_Messages_MessageType]  DEFAULT ('TEXT') FOR [MessageType]
GO
ALTER TABLE [dbo].[Messages] ADD  CONSTRAINT [DF_Messages_IsRead]  DEFAULT ((0)) FOR [IsRead]
GO
ALTER TABLE [dbo].[Messages] ADD  CONSTRAINT [DF_Messages_SentAt]  DEFAULT (sysutcdatetime()) FOR [SentAt]
GO
ALTER TABLE [dbo].[Notifications] ADD  CONSTRAINT [DF_Notifications_IsRead]  DEFAULT ((0)) FOR [IsRead]
GO
ALTER TABLE [dbo].[Notifications] ADD  CONSTRAINT [DF_Notifications_CreatedAt]  DEFAULT (sysutcdatetime()) FOR [CreatedAt]
GO
ALTER TABLE [dbo].[PasswordResetTokens] ADD  CONSTRAINT [DF_PasswordResetTokens_CreatedAt]  DEFAULT (sysutcdatetime()) FOR [CreatedAt]
GO
ALTER TABLE [dbo].[Payments] ADD  CONSTRAINT [DF_Payments_Status]  DEFAULT ('PENDING') FOR [Status]
GO
ALTER TABLE [dbo].[Payments] ADD  CONSTRAINT [DF_Payments_CreatedAt]  DEFAULT (sysutcdatetime()) FOR [CreatedAt]
GO
ALTER TABLE [dbo].[Payments] ADD  CONSTRAINT [DF_Payments_UpdatedAt]  DEFAULT (sysutcdatetime()) FOR [UpdatedAt]
GO
ALTER TABLE [dbo].[Properties] ADD  CONSTRAINT [DF_Properties_Status]  DEFAULT ('ACTIVE') FOR [Status]
GO
ALTER TABLE [dbo].[Properties] ADD  CONSTRAINT [DF_Properties_CreatedAt]  DEFAULT (sysutcdatetime()) FOR [CreatedAt]
GO
ALTER TABLE [dbo].[Properties] ADD  CONSTRAINT [DF_Properties_UpdatedAt]  DEFAULT (sysutcdatetime()) FOR [UpdatedAt]
GO
ALTER TABLE [dbo].[PropertyTypes] ADD  CONSTRAINT [DF_PropertyTypes_IsActive]  DEFAULT ((1)) FOR [IsActive]
GO
ALTER TABLE [dbo].[Provinces] ADD  CONSTRAINT [DF_Provinces_Type]  DEFAULT ('PROVINCE') FOR [ProvinceType]
GO
ALTER TABLE [dbo].[Provinces] ADD  CONSTRAINT [DF_Provinces_IsActive]  DEFAULT ((1)) FOR [IsActive]
GO
ALTER TABLE [dbo].[RefreshTokens] ADD  CONSTRAINT [DF_RefreshTokens_CreatedAt]  DEFAULT (sysutcdatetime()) FOR [CreatedAt]
GO
ALTER TABLE [dbo].[RentalContracts] ADD  CONSTRAINT [DF_RentalContracts_Deposit]  DEFAULT ((0)) FOR [DepositAmount]
GO
ALTER TABLE [dbo].[RentalContracts] ADD  CONSTRAINT [DF_RentalContracts_Status]  DEFAULT ('PENDING') FOR [Status]
GO
ALTER TABLE [dbo].[RentalContracts] ADD  CONSTRAINT [DF_RentalContracts_CreatedAt]  DEFAULT (sysutcdatetime()) FOR [CreatedAt]
GO
ALTER TABLE [dbo].[RentalRequests] ADD  CONSTRAINT [DF_RentalRequests_Status]  DEFAULT ('PENDING') FOR [Status]
GO
ALTER TABLE [dbo].[RentalRequests] ADD  CONSTRAINT [DF_RentalRequests_CreatedAt]  DEFAULT (sysutcdatetime()) FOR [CreatedAt]
GO
ALTER TABLE [dbo].[RentalRequests] ADD  CONSTRAINT [DF_RentalRequests_UpdatedAt]  DEFAULT (sysutcdatetime()) FOR [UpdatedAt]
GO
ALTER TABLE [dbo].[Reports] ADD  CONSTRAINT [DF_Reports_Status]  DEFAULT ('OPEN') FOR [Status]
GO
ALTER TABLE [dbo].[Reports] ADD  CONSTRAINT [DF_Reports_CreatedAt]  DEFAULT (sysutcdatetime()) FOR [CreatedAt]
GO
ALTER TABLE [dbo].[Reviews] ADD  CONSTRAINT [DF_Reviews_Status]  DEFAULT ('VISIBLE') FOR [Status]
GO
ALTER TABLE [dbo].[Reviews] ADD  CONSTRAINT [DF_Reviews_CreatedAt]  DEFAULT (sysutcdatetime()) FOR [CreatedAt]
GO
ALTER TABLE [dbo].[Reviews] ADD  CONSTRAINT [DF_Reviews_UpdatedAt]  DEFAULT (sysutcdatetime()) FOR [UpdatedAt]
GO
ALTER TABLE [dbo].[RoomImages] ADD  CONSTRAINT [DF_RoomImages_IsPrimary]  DEFAULT ((0)) FOR [IsPrimary]
GO
ALTER TABLE [dbo].[RoomImages] ADD  CONSTRAINT [DF_RoomImages_SortOrder]  DEFAULT ((0)) FOR [SortOrder]
GO
ALTER TABLE [dbo].[RoomImages] ADD  CONSTRAINT [DF_RoomImages_CreatedAt]  DEFAULT (sysutcdatetime()) FOR [CreatedAt]
GO
ALTER TABLE [dbo].[Rooms] ADD  CONSTRAINT [DF_Rooms_MaxOccupants]  DEFAULT ((1)) FOR [MaxOccupants]
GO
ALTER TABLE [dbo].[Rooms] ADD  CONSTRAINT [DF_Rooms_GenderPreference]  DEFAULT ('ALL') FOR [GenderPreference]
GO
ALTER TABLE [dbo].[Rooms] ADD  CONSTRAINT [DF_Rooms_ListingStatus]  DEFAULT ('DRAFT') FOR [ListingStatus]
GO
ALTER TABLE [dbo].[Rooms] ADD  CONSTRAINT [DF_Rooms_AvailabilityStatus]  DEFAULT ('AVAILABLE') FOR [AvailabilityStatus]
GO
ALTER TABLE [dbo].[Rooms] ADD  CONSTRAINT [DF_Rooms_ViewCount]  DEFAULT ((0)) FOR [ViewCount]
GO
ALTER TABLE [dbo].[Rooms] ADD  CONSTRAINT [DF_Rooms_CreatedAt]  DEFAULT (sysutcdatetime()) FOR [CreatedAt]
GO
ALTER TABLE [dbo].[Rooms] ADD  CONSTRAINT [DF_Rooms_UpdatedAt]  DEFAULT (sysutcdatetime()) FOR [UpdatedAt]
GO
ALTER TABLE [dbo].[RoomViewHistories] ADD  CONSTRAINT [DF_RoomViewHistories_FirstViewedAt]  DEFAULT (sysutcdatetime()) FOR [FirstViewedAt]
GO
ALTER TABLE [dbo].[RoomViewHistories] ADD  CONSTRAINT [DF_RoomViewHistories_LastViewedAt]  DEFAULT (sysutcdatetime()) FOR [LastViewedAt]
GO
ALTER TABLE [dbo].[RoomViewHistories] ADD  CONSTRAINT [DF_RoomViewHistories_ViewCount]  DEFAULT ((1)) FOR [ViewCount]
GO
ALTER TABLE [dbo].[SavedRooms] ADD  CONSTRAINT [DF_SavedRooms_SavedAt]  DEFAULT (sysutcdatetime()) FOR [SavedAt]
GO
ALTER TABLE [dbo].[StudentProfiles] ADD  CONSTRAINT [DF_StudentProfiles_IsVerified]  DEFAULT ((0)) FOR [IsVerified]
GO
ALTER TABLE [dbo].[StudentProfiles] ADD  CONSTRAINT [DF_StudentProfiles_CreatedAt]  DEFAULT (sysutcdatetime()) FOR [CreatedAt]
GO
ALTER TABLE [dbo].[StudentProfiles] ADD  CONSTRAINT [DF_StudentProfiles_UpdatedAt]  DEFAULT (sysutcdatetime()) FOR [UpdatedAt]
GO
ALTER TABLE [dbo].[Universities] ADD  CONSTRAINT [DF_Universities_IsActive]  DEFAULT ((1)) FOR [IsActive]
GO
ALTER TABLE [dbo].[UserDeviceTokens] ADD  CONSTRAINT [DF_UserDeviceTokens_Platform]  DEFAULT ('ANDROID') FOR [Platform]
GO
ALTER TABLE [dbo].[UserDeviceTokens] ADD  CONSTRAINT [DF_UserDeviceTokens_IsActive]  DEFAULT ((1)) FOR [IsActive]
GO
ALTER TABLE [dbo].[UserDeviceTokens] ADD  CONSTRAINT [DF_UserDeviceTokens_LastSeenAt]  DEFAULT (sysutcdatetime()) FOR [LastSeenAt]
GO
ALTER TABLE [dbo].[UserDeviceTokens] ADD  CONSTRAINT [DF_UserDeviceTokens_CreatedAt]  DEFAULT (sysutcdatetime()) FOR [CreatedAt]
GO
ALTER TABLE [dbo].[Users] ADD  CONSTRAINT [DF_Users_Status]  DEFAULT ('ACTIVE') FOR [Status]
GO
ALTER TABLE [dbo].[Users] ADD  CONSTRAINT [DF_Users_EmailVerified]  DEFAULT ((0)) FOR [EmailVerified]
GO
ALTER TABLE [dbo].[Users] ADD  CONSTRAINT [DF_Users_CreatedAt]  DEFAULT (sysutcdatetime()) FOR [CreatedAt]
GO
ALTER TABLE [dbo].[Users] ADD  CONSTRAINT [DF_Users_UpdatedAt]  DEFAULT (sysutcdatetime()) FOR [UpdatedAt]
GO
ALTER TABLE [dbo].[Users] ADD  CONSTRAINT [DF_Users_SecurityVersion]  DEFAULT ((1)) FOR [SecurityVersion]
GO
ALTER TABLE [dbo].[Users] ADD  CONSTRAINT [DF_Users_MustChangePassword]  DEFAULT ((0)) FOR [MustChangePassword]
GO
ALTER TABLE [dbo].[ViewingAppointmentHistories] ADD  CONSTRAINT [DF_ViewingAppointmentHistories_CreatedAt]  DEFAULT (sysutcdatetime()) FOR [CreatedAt]
GO
ALTER TABLE [dbo].[ViewingAppointments] ADD  CONSTRAINT [DF_ViewingAppointments_Status]  DEFAULT ('PENDING') FOR [Status]
GO
ALTER TABLE [dbo].[ViewingAppointments] ADD  CONSTRAINT [DF_ViewingAppointments_CreatedAt]  DEFAULT (sysutcdatetime()) FOR [CreatedAt]
GO
ALTER TABLE [dbo].[ViewingAppointments] ADD  CONSTRAINT [DF_ViewingAppointments_UpdatedAt]  DEFAULT (sysutcdatetime()) FOR [UpdatedAt]
GO
ALTER TABLE [dbo].[Wards] ADD  CONSTRAINT [DF_Wards_Type]  DEFAULT ('WARD') FOR [WardType]
GO
ALTER TABLE [dbo].[Wards] ADD  CONSTRAINT [DF_Wards_IsActive]  DEFAULT ((1)) FOR [IsActive]
GO
ALTER TABLE [dbo].[Conversations]  WITH CHECK ADD  CONSTRAINT [FK_Conversations_Rooms] FOREIGN KEY([RoomID])
REFERENCES [dbo].[Rooms] ([RoomID])
GO
ALTER TABLE [dbo].[Conversations] CHECK CONSTRAINT [FK_Conversations_Rooms]
GO
ALTER TABLE [dbo].[Conversations]  WITH CHECK ADD  CONSTRAINT [FK_Conversations_Students] FOREIGN KEY([StudentID])
REFERENCES [dbo].[StudentProfiles] ([StudentID])
GO
ALTER TABLE [dbo].[Conversations] CHECK CONSTRAINT [FK_Conversations_Students]
GO
ALTER TABLE [dbo].[LandlordProfiles]  WITH CHECK ADD  CONSTRAINT [FK_LandlordProfiles_Users] FOREIGN KEY([UserID])
REFERENCES [dbo].[Users] ([UserID])
ON DELETE CASCADE
GO
ALTER TABLE [dbo].[LandlordProfiles] CHECK CONSTRAINT [FK_LandlordProfiles_Users]
GO
ALTER TABLE [dbo].[LandlordProfiles]  WITH CHECK ADD  CONSTRAINT [FK_LandlordProfiles_VerifiedBy] FOREIGN KEY([VerifiedByUserID])
REFERENCES [dbo].[Users] ([UserID])
GO
ALTER TABLE [dbo].[LandlordProfiles] CHECK CONSTRAINT [FK_LandlordProfiles_VerifiedBy]
GO
ALTER TABLE [dbo].[Messages]  WITH CHECK ADD  CONSTRAINT [FK_Messages_Conversations] FOREIGN KEY([ConversationID])
REFERENCES [dbo].[Conversations] ([ConversationID])
ON DELETE CASCADE
GO
ALTER TABLE [dbo].[Messages] CHECK CONSTRAINT [FK_Messages_Conversations]
GO
ALTER TABLE [dbo].[Messages]  WITH CHECK ADD  CONSTRAINT [FK_Messages_Sender] FOREIGN KEY([SenderUserID])
REFERENCES [dbo].[Users] ([UserID])
GO
ALTER TABLE [dbo].[Messages] CHECK CONSTRAINT [FK_Messages_Sender]
GO
ALTER TABLE [dbo].[Notifications]  WITH CHECK ADD  CONSTRAINT [FK_Notifications_Users] FOREIGN KEY([UserID])
REFERENCES [dbo].[Users] ([UserID])
ON DELETE CASCADE
GO
ALTER TABLE [dbo].[Notifications] CHECK CONSTRAINT [FK_Notifications_Users]
GO
ALTER TABLE [dbo].[PasswordResetTokens]  WITH CHECK ADD  CONSTRAINT [FK_PasswordResetTokens_Users] FOREIGN KEY([UserID])
REFERENCES [dbo].[Users] ([UserID])
ON DELETE CASCADE
GO
ALTER TABLE [dbo].[PasswordResetTokens] CHECK CONSTRAINT [FK_PasswordResetTokens_Users]
GO
ALTER TABLE [dbo].[Payments]  WITH CHECK ADD  CONSTRAINT [FK_Payments_ConfirmedBy] FOREIGN KEY([ConfirmedByUserID])
REFERENCES [dbo].[Users] ([UserID])
GO
ALTER TABLE [dbo].[Payments] CHECK CONSTRAINT [FK_Payments_ConfirmedBy]
GO
ALTER TABLE [dbo].[Payments]  WITH CHECK ADD  CONSTRAINT [FK_Payments_Contracts] FOREIGN KEY([ContractID])
REFERENCES [dbo].[RentalContracts] ([ContractID])
GO
ALTER TABLE [dbo].[Payments] CHECK CONSTRAINT [FK_Payments_Contracts]
GO
ALTER TABLE [dbo].[Properties]  WITH CHECK ADD  CONSTRAINT [FK_Properties_Landlords] FOREIGN KEY([LandlordID])
REFERENCES [dbo].[LandlordProfiles] ([LandlordID])
GO
ALTER TABLE [dbo].[Properties] CHECK CONSTRAINT [FK_Properties_Landlords]
GO
ALTER TABLE [dbo].[Properties]  WITH CHECK ADD  CONSTRAINT [FK_Properties_PropertyTypes] FOREIGN KEY([PropertyTypeID])
REFERENCES [dbo].[PropertyTypes] ([PropertyTypeID])
GO
ALTER TABLE [dbo].[Properties] CHECK CONSTRAINT [FK_Properties_PropertyTypes]
GO
ALTER TABLE [dbo].[Properties]  WITH CHECK ADD  CONSTRAINT [FK_Properties_Provinces] FOREIGN KEY([ProvinceID])
REFERENCES [dbo].[Provinces] ([ProvinceID])
GO
ALTER TABLE [dbo].[Properties] CHECK CONSTRAINT [FK_Properties_Provinces]
GO
ALTER TABLE [dbo].[Properties]  WITH CHECK ADD  CONSTRAINT [FK_Properties_ProvinceWard] FOREIGN KEY([ProvinceID], [WardID])
REFERENCES [dbo].[Wards] ([ProvinceID], [WardID])
GO
ALTER TABLE [dbo].[Properties] CHECK CONSTRAINT [FK_Properties_ProvinceWard]
GO
ALTER TABLE [dbo].[RefreshTokens]  WITH CHECK ADD  CONSTRAINT [FK_RefreshTokens_Users] FOREIGN KEY([UserID])
REFERENCES [dbo].[Users] ([UserID])
ON DELETE CASCADE
GO
ALTER TABLE [dbo].[RefreshTokens] CHECK CONSTRAINT [FK_RefreshTokens_Users]
GO
ALTER TABLE [dbo].[RentalContracts]  WITH CHECK ADD  CONSTRAINT [FK_RentalContracts_RequestRoom] FOREIGN KEY([RentalRequestID], [RoomID])
REFERENCES [dbo].[RentalRequests] ([RentalRequestID], [RoomID])
GO
ALTER TABLE [dbo].[RentalContracts] CHECK CONSTRAINT [FK_RentalContracts_RequestRoom]
GO
ALTER TABLE [dbo].[RentalRequests]  WITH CHECK ADD  CONSTRAINT [FK_RentalRequests_Rooms] FOREIGN KEY([RoomID])
REFERENCES [dbo].[Rooms] ([RoomID])
GO
ALTER TABLE [dbo].[RentalRequests] CHECK CONSTRAINT [FK_RentalRequests_Rooms]
GO
ALTER TABLE [dbo].[RentalRequests]  WITH CHECK ADD  CONSTRAINT [FK_RentalRequests_Students] FOREIGN KEY([StudentID])
REFERENCES [dbo].[StudentProfiles] ([StudentID])
GO
ALTER TABLE [dbo].[RentalRequests] CHECK CONSTRAINT [FK_RentalRequests_Students]
GO
ALTER TABLE [dbo].[Reports]  WITH CHECK ADD  CONSTRAINT [FK_Reports_Reporter] FOREIGN KEY([ReporterUserID])
REFERENCES [dbo].[Users] ([UserID])
GO
ALTER TABLE [dbo].[Reports] CHECK CONSTRAINT [FK_Reports_Reporter]
GO
ALTER TABLE [dbo].[Reports]  WITH CHECK ADD  CONSTRAINT [FK_Reports_ResolvedBy] FOREIGN KEY([ResolvedByUserID])
REFERENCES [dbo].[Users] ([UserID])
GO
ALTER TABLE [dbo].[Reports] CHECK CONSTRAINT [FK_Reports_ResolvedBy]
GO
ALTER TABLE [dbo].[Reports]  WITH CHECK ADD  CONSTRAINT [FK_Reports_Rooms] FOREIGN KEY([RoomID])
REFERENCES [dbo].[Rooms] ([RoomID])
GO
ALTER TABLE [dbo].[Reports] CHECK CONSTRAINT [FK_Reports_Rooms]
GO
ALTER TABLE [dbo].[Reviews]  WITH CHECK ADD  CONSTRAINT [FK_Reviews_Contracts] FOREIGN KEY([ContractID])
REFERENCES [dbo].[RentalContracts] ([ContractID])
GO
ALTER TABLE [dbo].[Reviews] CHECK CONSTRAINT [FK_Reviews_Contracts]
GO
ALTER TABLE [dbo].[Reviews]  WITH CHECK ADD  CONSTRAINT [FK_Reviews_ModeratedBy] FOREIGN KEY([ModeratedByUserID])
REFERENCES [dbo].[Users] ([UserID])
GO
ALTER TABLE [dbo].[Reviews] CHECK CONSTRAINT [FK_Reviews_ModeratedBy]
GO
ALTER TABLE [dbo].[RoomAmenities]  WITH CHECK ADD  CONSTRAINT [FK_RoomAmenities_Amenities] FOREIGN KEY([AmenityID])
REFERENCES [dbo].[Amenities] ([AmenityID])
GO
ALTER TABLE [dbo].[RoomAmenities] CHECK CONSTRAINT [FK_RoomAmenities_Amenities]
GO
ALTER TABLE [dbo].[RoomAmenities]  WITH CHECK ADD  CONSTRAINT [FK_RoomAmenities_Rooms] FOREIGN KEY([RoomID])
REFERENCES [dbo].[Rooms] ([RoomID])
ON DELETE CASCADE
GO
ALTER TABLE [dbo].[RoomAmenities] CHECK CONSTRAINT [FK_RoomAmenities_Rooms]
GO
ALTER TABLE [dbo].[RoomImages]  WITH CHECK ADD  CONSTRAINT [FK_RoomImages_Rooms] FOREIGN KEY([RoomID])
REFERENCES [dbo].[Rooms] ([RoomID])
ON DELETE CASCADE
GO
ALTER TABLE [dbo].[RoomImages] CHECK CONSTRAINT [FK_RoomImages_Rooms]
GO
ALTER TABLE [dbo].[Rooms]  WITH CHECK ADD  CONSTRAINT [FK_Rooms_Properties] FOREIGN KEY([PropertyID])
REFERENCES [dbo].[Properties] ([PropertyID])
GO
ALTER TABLE [dbo].[Rooms] CHECK CONSTRAINT [FK_Rooms_Properties]
GO
ALTER TABLE [dbo].[Rooms]  WITH CHECK ADD  CONSTRAINT [FK_Rooms_ReviewedByUser] FOREIGN KEY([ReviewedByUserID])
REFERENCES [dbo].[Users] ([UserID])
GO
ALTER TABLE [dbo].[Rooms] CHECK CONSTRAINT [FK_Rooms_ReviewedByUser]
GO
ALTER TABLE [dbo].[RoomViewHistories]  WITH CHECK ADD  CONSTRAINT [FK_RoomViewHistories_Rooms] FOREIGN KEY([RoomID])
REFERENCES [dbo].[Rooms] ([RoomID])
ON DELETE CASCADE
GO
ALTER TABLE [dbo].[RoomViewHistories] CHECK CONSTRAINT [FK_RoomViewHistories_Rooms]
GO
ALTER TABLE [dbo].[RoomViewHistories]  WITH CHECK ADD  CONSTRAINT [FK_RoomViewHistories_Students] FOREIGN KEY([StudentID])
REFERENCES [dbo].[StudentProfiles] ([StudentID])
GO
ALTER TABLE [dbo].[RoomViewHistories] CHECK CONSTRAINT [FK_RoomViewHistories_Students]
GO
ALTER TABLE [dbo].[SavedRooms]  WITH CHECK ADD  CONSTRAINT [FK_SavedRooms_Rooms] FOREIGN KEY([RoomID])
REFERENCES [dbo].[Rooms] ([RoomID])
ON DELETE CASCADE
GO
ALTER TABLE [dbo].[SavedRooms] CHECK CONSTRAINT [FK_SavedRooms_Rooms]
GO
ALTER TABLE [dbo].[SavedRooms]  WITH CHECK ADD  CONSTRAINT [FK_SavedRooms_Students] FOREIGN KEY([StudentID])
REFERENCES [dbo].[StudentProfiles] ([StudentID])
GO
ALTER TABLE [dbo].[SavedRooms] CHECK CONSTRAINT [FK_SavedRooms_Students]
GO
ALTER TABLE [dbo].[StudentProfiles]  WITH CHECK ADD  CONSTRAINT [FK_StudentProfiles_Universities] FOREIGN KEY([UniversityID])
REFERENCES [dbo].[Universities] ([UniversityID])
GO
ALTER TABLE [dbo].[StudentProfiles] CHECK CONSTRAINT [FK_StudentProfiles_Universities]
GO
ALTER TABLE [dbo].[StudentProfiles]  WITH CHECK ADD  CONSTRAINT [FK_StudentProfiles_Users] FOREIGN KEY([UserID])
REFERENCES [dbo].[Users] ([UserID])
ON DELETE CASCADE
GO
ALTER TABLE [dbo].[StudentProfiles] CHECK CONSTRAINT [FK_StudentProfiles_Users]
GO
ALTER TABLE [dbo].[StudentProfiles]  WITH CHECK ADD  CONSTRAINT [FK_StudentProfiles_VerifiedBy] FOREIGN KEY([VerifiedByUserID])
REFERENCES [dbo].[Users] ([UserID])
GO
ALTER TABLE [dbo].[StudentProfiles] CHECK CONSTRAINT [FK_StudentProfiles_VerifiedBy]
GO
ALTER TABLE [dbo].[Universities]  WITH CHECK ADD  CONSTRAINT [FK_Universities_Provinces] FOREIGN KEY([ProvinceID])
REFERENCES [dbo].[Provinces] ([ProvinceID])
GO
ALTER TABLE [dbo].[Universities] CHECK CONSTRAINT [FK_Universities_Provinces]
GO
ALTER TABLE [dbo].[Universities]  WITH CHECK ADD  CONSTRAINT [FK_Universities_ProvinceWard] FOREIGN KEY([ProvinceID], [WardID])
REFERENCES [dbo].[Wards] ([ProvinceID], [WardID])
GO
ALTER TABLE [dbo].[Universities] CHECK CONSTRAINT [FK_Universities_ProvinceWard]
GO
ALTER TABLE [dbo].[UserDeviceTokens]  WITH CHECK ADD  CONSTRAINT [FK_UserDeviceTokens_Users] FOREIGN KEY([UserID])
REFERENCES [dbo].[Users] ([UserID])
ON DELETE CASCADE
GO
ALTER TABLE [dbo].[UserDeviceTokens] CHECK CONSTRAINT [FK_UserDeviceTokens_Users]
GO
ALTER TABLE [dbo].[Users]  WITH CHECK ADD  CONSTRAINT [FK_Users_LockedBy] FOREIGN KEY([LockedByUserID])
REFERENCES [dbo].[Users] ([UserID])
GO
ALTER TABLE [dbo].[Users] CHECK CONSTRAINT [FK_Users_LockedBy]
GO
ALTER TABLE [dbo].[Users]  WITH CHECK ADD  CONSTRAINT [FK_Users_PasswordResetByUser] FOREIGN KEY([PasswordResetByUserId])
REFERENCES [dbo].[Users] ([UserID])
GO
ALTER TABLE [dbo].[Users] CHECK CONSTRAINT [FK_Users_PasswordResetByUser]
GO
ALTER TABLE [dbo].[Users]  WITH CHECK ADD  CONSTRAINT [FK_Users_Roles] FOREIGN KEY([RoleID])
REFERENCES [dbo].[Roles] ([RoleID])
GO
ALTER TABLE [dbo].[Users] CHECK CONSTRAINT [FK_Users_Roles]
GO
ALTER TABLE [dbo].[ViewingAppointmentHistories]  WITH CHECK ADD  CONSTRAINT [FK_ViewingAppointmentHistories_Actor] FOREIGN KEY([ActorUserID])
REFERENCES [dbo].[Users] ([UserID])
GO
ALTER TABLE [dbo].[ViewingAppointmentHistories] CHECK CONSTRAINT [FK_ViewingAppointmentHistories_Actor]
GO
ALTER TABLE [dbo].[ViewingAppointmentHistories]  WITH CHECK ADD  CONSTRAINT [FK_ViewingAppointmentHistories_Appointment] FOREIGN KEY([AppointmentID])
REFERENCES [dbo].[ViewingAppointments] ([AppointmentID])
GO
ALTER TABLE [dbo].[ViewingAppointmentHistories] CHECK CONSTRAINT [FK_ViewingAppointmentHistories_Appointment]
GO
ALTER TABLE [dbo].[ViewingAppointments]  WITH CHECK ADD  CONSTRAINT [FK_ViewingAppointments_Rooms] FOREIGN KEY([RoomID])
REFERENCES [dbo].[Rooms] ([RoomID])
GO
ALTER TABLE [dbo].[ViewingAppointments] CHECK CONSTRAINT [FK_ViewingAppointments_Rooms]
GO
ALTER TABLE [dbo].[ViewingAppointments]  WITH CHECK ADD  CONSTRAINT [FK_ViewingAppointments_Students] FOREIGN KEY([StudentID])
REFERENCES [dbo].[StudentProfiles] ([StudentID])
GO
ALTER TABLE [dbo].[ViewingAppointments] CHECK CONSTRAINT [FK_ViewingAppointments_Students]
GO
ALTER TABLE [dbo].[Wards]  WITH CHECK ADD  CONSTRAINT [FK_Wards_Provinces] FOREIGN KEY([ProvinceID])
REFERENCES [dbo].[Provinces] ([ProvinceID])
GO
ALTER TABLE [dbo].[Wards] CHECK CONSTRAINT [FK_Wards_Provinces]
GO
ALTER TABLE [dbo].[Messages]  WITH CHECK ADD  CONSTRAINT [CK_Messages_Content] CHECK  (([MessageType]='TEXT' AND [Content] IS NOT NULL OR [MessageType]='IMAGE' AND [ImageURL] IS NOT NULL))
GO
ALTER TABLE [dbo].[Messages] CHECK CONSTRAINT [CK_Messages_Content]
GO
ALTER TABLE [dbo].[Messages]  WITH CHECK ADD  CONSTRAINT [CK_Messages_Type] CHECK  (([MessageType]='IMAGE' OR [MessageType]='TEXT'))
GO
ALTER TABLE [dbo].[Messages] CHECK CONSTRAINT [CK_Messages_Type]
GO
ALTER TABLE [dbo].[Payments]  WITH CHECK ADD  CONSTRAINT [CK_Payments_Amount] CHECK  (([Amount]>(0)))
GO
ALTER TABLE [dbo].[Payments] CHECK CONSTRAINT [CK_Payments_Amount]
GO
ALTER TABLE [dbo].[Payments]  WITH CHECK ADD  CONSTRAINT [CK_Payments_Method] CHECK  (([PaymentMethod] IS NULL OR ([PaymentMethod]='OTHER' OR [PaymentMethod]='BANK_TRANSFER' OR [PaymentMethod]='CASH')))
GO
ALTER TABLE [dbo].[Payments] CHECK CONSTRAINT [CK_Payments_Method]
GO
ALTER TABLE [dbo].[Payments]  WITH CHECK ADD  CONSTRAINT [CK_Payments_Status] CHECK  (([Status]='FAILED' OR [Status]='CANCELLED' OR [Status]='PAID' OR [Status]='PENDING'))
GO
ALTER TABLE [dbo].[Payments] CHECK CONSTRAINT [CK_Payments_Status]
GO
ALTER TABLE [dbo].[Payments]  WITH CHECK ADD  CONSTRAINT [CK_Payments_Type] CHECK  (([PaymentType]='OTHER' OR [PaymentType]='UTILITY' OR [PaymentType]='RENT' OR [PaymentType]='DEPOSIT'))
GO
ALTER TABLE [dbo].[Payments] CHECK CONSTRAINT [CK_Payments_Type]
GO
ALTER TABLE [dbo].[Properties]  WITH CHECK ADD  CONSTRAINT [CK_Properties_Latitude] CHECK  (([Latitude] IS NULL OR [Latitude]>=(-90) AND [Latitude]<=(90)))
GO
ALTER TABLE [dbo].[Properties] CHECK CONSTRAINT [CK_Properties_Latitude]
GO
ALTER TABLE [dbo].[Properties]  WITH CHECK ADD  CONSTRAINT [CK_Properties_Longitude] CHECK  (([Longitude] IS NULL OR [Longitude]>=(-180) AND [Longitude]<=(180)))
GO
ALTER TABLE [dbo].[Properties] CHECK CONSTRAINT [CK_Properties_Longitude]
GO
ALTER TABLE [dbo].[Properties]  WITH CHECK ADD  CONSTRAINT [CK_Properties_Status] CHECK  (([Status]='INACTIVE' OR [Status]='ACTIVE'))
GO
ALTER TABLE [dbo].[Properties] CHECK CONSTRAINT [CK_Properties_Status]
GO
ALTER TABLE [dbo].[Provinces]  WITH CHECK ADD  CONSTRAINT [CK_Provinces_Type] CHECK  (([ProvinceType]='MUNICIPALITY' OR [ProvinceType]='PROVINCE'))
GO
ALTER TABLE [dbo].[Provinces] CHECK CONSTRAINT [CK_Provinces_Type]
GO
ALTER TABLE [dbo].[RentalContracts]  WITH CHECK ADD  CONSTRAINT [CK_RentalContracts_Dates] CHECK  (([EndDate] IS NULL OR [EndDate]>=[StartDate]))
GO
ALTER TABLE [dbo].[RentalContracts] CHECK CONSTRAINT [CK_RentalContracts_Dates]
GO
ALTER TABLE [dbo].[RentalContracts]  WITH CHECK ADD  CONSTRAINT [CK_RentalContracts_Deposit] CHECK  (([DepositAmount]>=(0)))
GO
ALTER TABLE [dbo].[RentalContracts] CHECK CONSTRAINT [CK_RentalContracts_Deposit]
GO
ALTER TABLE [dbo].[RentalContracts]  WITH CHECK ADD  CONSTRAINT [CK_RentalContracts_MonthlyRent] CHECK  (([MonthlyRent]>=(0)))
GO
ALTER TABLE [dbo].[RentalContracts] CHECK CONSTRAINT [CK_RentalContracts_MonthlyRent]
GO
ALTER TABLE [dbo].[RentalContracts]  WITH CHECK ADD  CONSTRAINT [CK_RentalContracts_Status] CHECK  (([Status]='CANCELLED' OR [Status]='COMPLETED' OR [Status]='ACTIVE' OR [Status]='PENDING'))
GO
ALTER TABLE [dbo].[RentalContracts] CHECK CONSTRAINT [CK_RentalContracts_Status]
GO
ALTER TABLE [dbo].[RentalRequests]  WITH CHECK ADD  CONSTRAINT [CK_RentalRequests_Duration] CHECK  (([DurationMonths] IS NULL OR [DurationMonths]>(0)))
GO
ALTER TABLE [dbo].[RentalRequests] CHECK CONSTRAINT [CK_RentalRequests_Duration]
GO
ALTER TABLE [dbo].[RentalRequests]  WITH CHECK ADD  CONSTRAINT [CK_RentalRequests_Status] CHECK  (([Status]='CANCELLED' OR [Status]='REJECTED' OR [Status]='APPROVED' OR [Status]='PENDING'))
GO
ALTER TABLE [dbo].[RentalRequests] CHECK CONSTRAINT [CK_RentalRequests_Status]
GO
ALTER TABLE [dbo].[Reports]  WITH CHECK ADD  CONSTRAINT [CK_Reports_Status] CHECK  (([Status]='REJECTED' OR [Status]='RESOLVED' OR [Status]='OPEN'))
GO
ALTER TABLE [dbo].[Reports] CHECK CONSTRAINT [CK_Reports_Status]
GO
ALTER TABLE [dbo].[Reviews]  WITH CHECK ADD  CONSTRAINT [CK_Reviews_Rating] CHECK  (([Rating]>=(1) AND [Rating]<=(5)))
GO
ALTER TABLE [dbo].[Reviews] CHECK CONSTRAINT [CK_Reviews_Rating]
GO
ALTER TABLE [dbo].[Reviews]  WITH CHECK ADD  CONSTRAINT [CK_Reviews_Status] CHECK  (([Status]='HIDDEN' OR [Status]='VISIBLE'))
GO
ALTER TABLE [dbo].[Reviews] CHECK CONSTRAINT [CK_Reviews_Status]
GO
ALTER TABLE [dbo].[RoomImages]  WITH CHECK ADD  CONSTRAINT [CK_RoomImages_SortOrder] CHECK  (([SortOrder]>=(0)))
GO
ALTER TABLE [dbo].[RoomImages] CHECK CONSTRAINT [CK_RoomImages_SortOrder]
GO
ALTER TABLE [dbo].[Rooms]  WITH CHECK ADD  CONSTRAINT [CK_Rooms_Area] CHECK  (([AreaM2]>(0)))
GO
ALTER TABLE [dbo].[Rooms] CHECK CONSTRAINT [CK_Rooms_Area]
GO
ALTER TABLE [dbo].[Rooms]  WITH CHECK ADD  CONSTRAINT [CK_Rooms_AvailabilityStatus] CHECK  (([AvailabilityStatus]='RENTED' OR [AvailabilityStatus]='RESERVED' OR [AvailabilityStatus]='AVAILABLE'))
GO
ALTER TABLE [dbo].[Rooms] CHECK CONSTRAINT [CK_Rooms_AvailabilityStatus]
GO
ALTER TABLE [dbo].[Rooms]  WITH CHECK ADD  CONSTRAINT [CK_Rooms_Deposit] CHECK  (([DepositAmount] IS NULL OR [DepositAmount]>=(0)))
GO
ALTER TABLE [dbo].[Rooms] CHECK CONSTRAINT [CK_Rooms_Deposit]
GO
ALTER TABLE [dbo].[Rooms]  WITH CHECK ADD  CONSTRAINT [CK_Rooms_ElectricityPrice] CHECK  (([ElectricityPrice] IS NULL OR [ElectricityPrice]>=(0)))
GO
ALTER TABLE [dbo].[Rooms] CHECK CONSTRAINT [CK_Rooms_ElectricityPrice]
GO
ALTER TABLE [dbo].[Rooms]  WITH CHECK ADD  CONSTRAINT [CK_Rooms_GenderPreference] CHECK  (([GenderPreference]='FEMALE' OR [GenderPreference]='MALE' OR [GenderPreference]='ALL'))
GO
ALTER TABLE [dbo].[Rooms] CHECK CONSTRAINT [CK_Rooms_GenderPreference]
GO
ALTER TABLE [dbo].[Rooms]  WITH CHECK ADD  CONSTRAINT [CK_Rooms_InternetPrice] CHECK  (([InternetPrice] IS NULL OR [InternetPrice]>=(0)))
GO
ALTER TABLE [dbo].[Rooms] CHECK CONSTRAINT [CK_Rooms_InternetPrice]
GO
ALTER TABLE [dbo].[Rooms]  WITH CHECK ADD  CONSTRAINT [CK_Rooms_ListingStatus] CHECK  (([ListingStatus]='HIDDEN' OR [ListingStatus]='REJECTED' OR [ListingStatus]='PUBLISHED' OR [ListingStatus]='PENDING' OR [ListingStatus]='DRAFT'))
GO
ALTER TABLE [dbo].[Rooms] CHECK CONSTRAINT [CK_Rooms_ListingStatus]
GO
ALTER TABLE [dbo].[Rooms]  WITH CHECK ADD  CONSTRAINT [CK_Rooms_MaxOccupants] CHECK  (([MaxOccupants]>(0)))
GO
ALTER TABLE [dbo].[Rooms] CHECK CONSTRAINT [CK_Rooms_MaxOccupants]
GO
ALTER TABLE [dbo].[Rooms]  WITH CHECK ADD  CONSTRAINT [CK_Rooms_ParkingFee] CHECK  (([ParkingFee] IS NULL OR [ParkingFee]>=(0)))
GO
ALTER TABLE [dbo].[Rooms] CHECK CONSTRAINT [CK_Rooms_ParkingFee]
GO
ALTER TABLE [dbo].[Rooms]  WITH CHECK ADD  CONSTRAINT [CK_Rooms_RentPrice] CHECK  (([RentPrice]>=(0)))
GO
ALTER TABLE [dbo].[Rooms] CHECK CONSTRAINT [CK_Rooms_RentPrice]
GO
ALTER TABLE [dbo].[Rooms]  WITH CHECK ADD  CONSTRAINT [CK_Rooms_ServiceFee] CHECK  (([ServiceFee] IS NULL OR [ServiceFee]>=(0)))
GO
ALTER TABLE [dbo].[Rooms] CHECK CONSTRAINT [CK_Rooms_ServiceFee]
GO
ALTER TABLE [dbo].[Rooms]  WITH CHECK ADD  CONSTRAINT [CK_Rooms_ViewCount] CHECK  (([ViewCount]>=(0)))
GO
ALTER TABLE [dbo].[Rooms] CHECK CONSTRAINT [CK_Rooms_ViewCount]
GO
ALTER TABLE [dbo].[Rooms]  WITH CHECK ADD  CONSTRAINT [CK_Rooms_WaterPrice] CHECK  (([WaterPrice] IS NULL OR [WaterPrice]>=(0)))
GO
ALTER TABLE [dbo].[Rooms] CHECK CONSTRAINT [CK_Rooms_WaterPrice]
GO
ALTER TABLE [dbo].[RoomViewHistories]  WITH CHECK ADD  CONSTRAINT [CK_RoomViewHistories_Times] CHECK  (([LastViewedAt]>=[FirstViewedAt]))
GO
ALTER TABLE [dbo].[RoomViewHistories] CHECK CONSTRAINT [CK_RoomViewHistories_Times]
GO
ALTER TABLE [dbo].[RoomViewHistories]  WITH CHECK ADD  CONSTRAINT [CK_RoomViewHistories_ViewCount] CHECK  (([ViewCount]>(0)))
GO
ALTER TABLE [dbo].[RoomViewHistories] CHECK CONSTRAINT [CK_RoomViewHistories_ViewCount]
GO
ALTER TABLE [dbo].[Universities]  WITH CHECK ADD  CONSTRAINT [CK_Universities_Latitude] CHECK  (([Latitude] IS NULL OR [Latitude]>=(-90) AND [Latitude]<=(90)))
GO
ALTER TABLE [dbo].[Universities] CHECK CONSTRAINT [CK_Universities_Latitude]
GO
ALTER TABLE [dbo].[Universities]  WITH CHECK ADD  CONSTRAINT [CK_Universities_Longitude] CHECK  (([Longitude] IS NULL OR [Longitude]>=(-180) AND [Longitude]<=(180)))
GO
ALTER TABLE [dbo].[Universities] CHECK CONSTRAINT [CK_Universities_Longitude]
GO
ALTER TABLE [dbo].[Universities]  WITH CHECK ADD  CONSTRAINT [CK_Universities_WardRequiresProvince] CHECK  (([WardID] IS NULL OR [ProvinceID] IS NOT NULL))
GO
ALTER TABLE [dbo].[Universities] CHECK CONSTRAINT [CK_Universities_WardRequiresProvince]
GO
ALTER TABLE [dbo].[UserDeviceTokens]  WITH CHECK ADD  CONSTRAINT [CK_UserDeviceTokens_Platform] CHECK  (([Platform]='WEB' OR [Platform]='ANDROID'))
GO
ALTER TABLE [dbo].[UserDeviceTokens] CHECK CONSTRAINT [CK_UserDeviceTokens_Platform]
GO
ALTER TABLE [dbo].[Users]  WITH CHECK ADD  CONSTRAINT [CK_Users_PasswordResetMetadata] CHECK  (([PasswordResetAt] IS NULL AND [PasswordResetByUserId] IS NULL OR [PasswordResetAt] IS NOT NULL AND [PasswordResetByUserId] IS NOT NULL))
GO
ALTER TABLE [dbo].[Users] CHECK CONSTRAINT [CK_Users_PasswordResetMetadata]
GO
ALTER TABLE [dbo].[Users]  WITH CHECK ADD  CONSTRAINT [CK_Users_SecurityVersion] CHECK  (([SecurityVersion]>=(1)))
GO
ALTER TABLE [dbo].[Users] CHECK CONSTRAINT [CK_Users_SecurityVersion]
GO
ALTER TABLE [dbo].[Users]  WITH CHECK ADD  CONSTRAINT [CK_Users_Status] CHECK  (([Status]='LOCKED' OR [Status]='ACTIVE'))
GO
ALTER TABLE [dbo].[Users] CHECK CONSTRAINT [CK_Users_Status]
GO
ALTER TABLE [dbo].[Users]  WITH CHECK ADD  CONSTRAINT [CK_Users_TemporaryPassword] CHECK  (([MustChangePassword]=(0) AND [TemporaryPasswordExpiresAt] IS NULL OR [MustChangePassword]=(1) AND [TemporaryPasswordExpiresAt] IS NOT NULL AND [PasswordResetAt] IS NOT NULL AND [PasswordResetByUserId] IS NOT NULL AND [TemporaryPasswordExpiresAt]>[PasswordResetAt]))
GO
ALTER TABLE [dbo].[Users] CHECK CONSTRAINT [CK_Users_TemporaryPassword]
GO
ALTER TABLE [dbo].[ViewingAppointments]  WITH CHECK ADD  CONSTRAINT [CK_ViewingAppointments_ProposedAt] CHECK  (([Status]='PROPOSED' AND [ProposedAt] IS NOT NULL OR [Status]<>'PROPOSED' AND [ProposedAt] IS NULL))
GO
ALTER TABLE [dbo].[ViewingAppointments] CHECK CONSTRAINT [CK_ViewingAppointments_ProposedAt]
GO
ALTER TABLE [dbo].[ViewingAppointments]  WITH CHECK ADD  CONSTRAINT [CK_ViewingAppointments_Status] CHECK  (([Status]='REJECTED' OR [Status]='CANCELLED' OR [Status]='COMPLETED' OR [Status]='CONFIRMED' OR [Status]='PROPOSED' OR [Status]='PENDING'))
GO
ALTER TABLE [dbo].[ViewingAppointments] CHECK CONSTRAINT [CK_ViewingAppointments_Status]
GO
ALTER TABLE [dbo].[Wards]  WITH CHECK ADD  CONSTRAINT [CK_Wards_Type] CHECK  (([WardType]='SPECIAL_ZONE' OR [WardType]='COMMUNE' OR [WardType]='WARD'))
GO
ALTER TABLE [dbo].[Wards] CHECK CONSTRAINT [CK_Wards_Type]
GO

-- ============================================================================
-- SEED DATA: ONE TRANSACTION. ALL foreign keys & CHECKs from original apply.
-- ============================================================================

SET NOCOUNT ON;
SET XACT_ABORT ON;
BEGIN TRY
    BEGIN TRANSACTION;
    DECLARE @SeedNow datetime2(7) = SYSUTCDATETIME();


    -- Roles: 3 seed records

    SET IDENTITY_INSERT dbo.[Roles] ON;

    INSERT INTO dbo.[Roles] ([RoleID], [RoleCode], [RoleName])
    VALUES (1, 'ADMIN', N'Quản trị viên');

    INSERT INTO dbo.[Roles] ([RoleID], [RoleCode], [RoleName])
    VALUES (2, 'STUDENT', N'Sinh viên');

    INSERT INTO dbo.[Roles] ([RoleID], [RoleCode], [RoleName])
    VALUES (3, 'LANDLORD', N'Chủ trọ');

    SET IDENTITY_INSERT dbo.[Roles] OFF;


    -- Users: 7 seed records

    SET IDENTITY_INSERT dbo.[Users] ON;

    INSERT INTO dbo.[Users] ([UserID], [RoleID], [Email], [FullName], [PasswordHash], [Status], [EmailVerified], [SecurityVersion], [MustChangePassword], [CreatedAt], [UpdatedAt])
    VALUES (1, 1, 'hovanhoang959@gmail.com', N'Hồ Văn Hoàng', 'AQAAAAIAAYagAAAAENrPelQkxNfvcrNdnz1GIxQDiN663mj7DTW3E11ESBTam2HmJKGBlM+uj/76AVM5kA==', 'ACTIVE', 1, 1, 0, DATEADD(DAY, -45, @SeedNow), DATEADD(DAY, -1, @SeedNow));

    INSERT INTO dbo.[Users] ([UserID], [RoleID], [Email], [FullName], [PasswordHash], [Status], [EmailVerified], [SecurityVersion], [MustChangePassword], [CreatedAt], [UpdatedAt])
    VALUES (2, 2, 'vanhoang251806@gmail.com', N'Hồ Văn Hoàng', 'AQAAAAIAAYagAAAAEEcQ3+xAUU4iXtJICTD7688zMrAir38/ptUAa9rVMiyy70gLAL7gYLm1j5xRv9NsMA==', 'ACTIVE', 1, 1, 0, DATEADD(DAY, -45, @SeedNow), DATEADD(DAY, -1, @SeedNow));

    INSERT INTO dbo.[Users] ([UserID], [RoleID], [Email], [FullName], [PasswordHash], [Status], [EmailVerified], [SecurityVersion], [MustChangePassword], [CreatedAt], [UpdatedAt])
    VALUES (3, 2, 'hoangnhat250606@gmail.com', N'Hoàng Văn Quốc Nhật', 'AQAAAAIAAYagAAAAENCbUfF7GUK1d/6FvLa6IKXjjrLBxDdpFrZxwh4RllTPbZYUnwGs7gHNmoNHteNefA==', 'ACTIVE', 1, 1, 0, DATEADD(DAY, -45, @SeedNow), DATEADD(DAY, -1, @SeedNow));

    INSERT INTO dbo.[Users] ([UserID], [RoleID], [Email], [FullName], [PasswordHash], [Status], [EmailVerified], [SecurityVersion], [MustChangePassword], [CreatedAt], [UpdatedAt])
    VALUES (4, 2, 'quang21042006@gmail.com', N'Hoàng Đình Vĩnh Quang', 'AQAAAAIAAYagAAAAENKYQ9eJAPkvQPbBs8mqFGRT0Vgb3J8D76udHSNRmdV7fd0Hqh1gq9QIKE58imy6wA==', 'ACTIVE', 1, 1, 0, DATEADD(DAY, -45, @SeedNow), DATEADD(DAY, -1, @SeedNow));

    INSERT INTO dbo.[Users] ([UserID], [RoleID], [Email], [FullName], [PasswordHash], [Status], [EmailVerified], [SecurityVersion], [MustChangePassword], [CreatedAt], [UpdatedAt])
    VALUES (5, 3, 'vanhoangcoder@gmail.com', N'Hồ Văn Hoàng', 'AQAAAAIAAYagAAAAEBnGM6/psOpkBlTFOdShu1vn0vcc/1Od5y7/4aXQOmwAVSLl+/5nQSkQgbLYrtF7Sw==', 'ACTIVE', 1, 1, 0, DATEADD(DAY, -45, @SeedNow), DATEADD(DAY, -1, @SeedNow));

    INSERT INTO dbo.[Users] ([UserID], [RoleID], [Email], [FullName], [PasswordHash], [Status], [EmailVerified], [SecurityVersion], [MustChangePassword], [CreatedAt], [UpdatedAt])
    VALUES (6, 3, 'hoangnhat250607@gmail.com', N'Hoàng Văn Quốc Nhật', 'AQAAAAIAAYagAAAAEJGgU8NCTOKX3FUS29STeU0ATld4EoVdh+Gbt1/agsLfgTCJ33aqUIZtpfFllL/fvQ==', 'ACTIVE', 1, 1, 0, DATEADD(DAY, -45, @SeedNow), DATEADD(DAY, -1, @SeedNow));

    INSERT INTO dbo.[Users] ([UserID], [RoleID], [Email], [FullName], [PasswordHash], [Status], [EmailVerified], [SecurityVersion], [MustChangePassword], [CreatedAt], [UpdatedAt])
    VALUES (7, 3, 'quang21042007@gmail.com', N'Hoàng Đình Vĩnh Quang', 'AQAAAAIAAYagAAAAENsnJ3JKpYelIXbHL7h0acuuT38ES3cgg9pf0T9v/BKP41tVaKShLwbNgmUWElq9sA==', 'ACTIVE', 1, 1, 0, DATEADD(DAY, -45, @SeedNow), DATEADD(DAY, -1, @SeedNow));

    SET IDENTITY_INSERT dbo.[Users] OFF;


    -- Provinces: 2 seed records

    SET IDENTITY_INSERT dbo.[Provinces] ON;

    INSERT INTO dbo.[Provinces] ([ProvinceID], [ProvinceCode], [ProvinceName], [ProvinceType], [IsActive])
    VALUES (1, '48', N'Thành phố Đà Nẵng', 'MUNICIPALITY', 1);

    INSERT INTO dbo.[Provinces] ([ProvinceID], [ProvinceCode], [ProvinceName], [ProvinceType], [IsActive])
    VALUES (2, '46', N'Thành phố Huế', 'MUNICIPALITY', 1);

    SET IDENTITY_INSERT dbo.[Provinces] OFF;


    -- Wards: 7 seed records

    SET IDENTITY_INSERT dbo.[Wards] ON;

    INSERT INTO dbo.[Wards] ([WardID], [ProvinceID], [WardCode], [WardName], [WardType], [IsActive])
    VALUES (1, 1, 'DN_HK', N'Phường Hòa Khánh', 'WARD', 1);

    INSERT INTO dbo.[Wards] ([WardID], [ProvinceID], [WardCode], [WardName], [WardType], [IsActive])
    VALUES (2, 1, 'DN_TK', N'Phường Thanh Khê', 'WARD', 1);

    INSERT INTO dbo.[Wards] ([WardID], [ProvinceID], [WardCode], [WardName], [WardType], [IsActive])
    VALUES (3, 1, 'DN_HC', N'Phường Hải Châu', 'WARD', 1);

    INSERT INTO dbo.[Wards] ([WardID], [ProvinceID], [WardCode], [WardName], [WardType], [IsActive])
    VALUES (4, 1, 'DN_NHS', N'Phường Ngũ Hành Sơn', 'WARD', 1);

    INSERT INTO dbo.[Wards] ([WardID], [ProvinceID], [WardCode], [WardName], [WardType], [IsActive])
    VALUES (5, 1, 'DN_HX', N'Phường Hòa Xuân', 'WARD', 1);

    INSERT INTO dbo.[Wards] ([WardID], [ProvinceID], [WardCode], [WardName], [WardType], [IsActive])
    VALUES (6, 1, 'DN_AK', N'Phường An Khê', 'WARD', 1);

    INSERT INTO dbo.[Wards] ([WardID], [ProvinceID], [WardCode], [WardName], [WardType], [IsActive])
    VALUES (7, 2, 'HUE_PA', N'Phường Phú An', 'WARD', 1);

    SET IDENTITY_INSERT dbo.[Wards] OFF;


    -- Universities: 5 seed records

    SET IDENTITY_INSERT dbo.[Universities] ON;

    INSERT INTO dbo.[Universities] ([UniversityID], [UniversityName], [ProvinceID], [WardID], [AddressLine], [Latitude], [Longitude], [IsActive])
    VALUES (1, N'Trường Đại học Bách khoa - Đại học Đà Nẵng', 1, NULL, NULL, 16.073856463278002, 108.15044835393425, 1);

    INSERT INTO dbo.[Universities] ([UniversityID], [UniversityName], [ProvinceID], [WardID], [AddressLine], [Latitude], [Longitude], [IsActive])
    VALUES (2, N'Trường Đại học Sư phạm Kỹ thuật - Đại học Đà Nẵng', 1, NULL, NULL, 16.081902477049077, 108.23397968876795, 1);

    INSERT INTO dbo.[Universities] ([UniversityID], [UniversityName], [ProvinceID], [WardID], [AddressLine], [Latitude], [Longitude], [IsActive])
    VALUES (3, N'Trường Đại học Kinh tế - Đại học Đà Nẵng', 1, NULL, NULL, 16.047620321429743, 108.2402673306597, 1);

    INSERT INTO dbo.[Universities] ([UniversityID], [UniversityName], [ProvinceID], [WardID], [AddressLine], [Latitude], [Longitude], [IsActive])
    VALUES (4, N'Đại học Duy Tân', 1, NULL, NULL, 16.061424948504484, 108.22059043767081, 1);

    INSERT INTO dbo.[Universities] ([UniversityID], [UniversityName], [ProvinceID], [WardID], [AddressLine], [Latitude], [Longitude], [IsActive])
    VALUES (5, N'Trường Đại học Khoa học - Đại học Huế', 2, NULL, NULL, 16.459244632920043, 107.5930635116107, 1);

    SET IDENTITY_INSERT dbo.[Universities] OFF;


    -- PropertyTypes: 4 seed records

    SET IDENTITY_INSERT dbo.[PropertyTypes] ON;

    INSERT INTO dbo.[PropertyTypes] ([PropertyTypeID], [TypeName], [IsActive])
    VALUES (1, N'Nhà trọ', 1);

    INSERT INTO dbo.[PropertyTypes] ([PropertyTypeID], [TypeName], [IsActive])
    VALUES (2, N'Chung cư mini', 1);

    INSERT INTO dbo.[PropertyTypes] ([PropertyTypeID], [TypeName], [IsActive])
    VALUES (3, N'Nhà nguyên căn', 1);

    INSERT INTO dbo.[PropertyTypes] ([PropertyTypeID], [TypeName], [IsActive])
    VALUES (4, N'Ký túc xá tư nhân', 1);

    SET IDENTITY_INSERT dbo.[PropertyTypes] OFF;


    -- Amenities: 12 seed records

    SET IDENTITY_INSERT dbo.[Amenities] ON;

    INSERT INTO dbo.[Amenities] ([AmenityID], [AmenityName], [IconURL], [IsActive])
    VALUES (1, N'Wi-Fi', NULL, 1);

    INSERT INTO dbo.[Amenities] ([AmenityID], [AmenityName], [IconURL], [IsActive])
    VALUES (2, N'Điều hòa', NULL, 1);

    INSERT INTO dbo.[Amenities] ([AmenityID], [AmenityName], [IconURL], [IsActive])
    VALUES (3, N'Giường', NULL, 1);

    INSERT INTO dbo.[Amenities] ([AmenityID], [AmenityName], [IconURL], [IsActive])
    VALUES (4, N'Tủ quần áo', NULL, 1);

    INSERT INTO dbo.[Amenities] ([AmenityID], [AmenityName], [IconURL], [IsActive])
    VALUES (5, N'Máy giặt', NULL, 1);

    INSERT INTO dbo.[Amenities] ([AmenityID], [AmenityName], [IconURL], [IsActive])
    VALUES (6, N'Bếp riêng', NULL, 1);

    INSERT INTO dbo.[Amenities] ([AmenityID], [AmenityName], [IconURL], [IsActive])
    VALUES (7, N'Nhà vệ sinh riêng', NULL, 1);

    INSERT INTO dbo.[Amenities] ([AmenityID], [AmenityName], [IconURL], [IsActive])
    VALUES (8, N'Ban công', NULL, 1);

    INSERT INTO dbo.[Amenities] ([AmenityID], [AmenityName], [IconURL], [IsActive])
    VALUES (9, N'Chỗ để xe', NULL, 1);

    INSERT INTO dbo.[Amenities] ([AmenityID], [AmenityName], [IconURL], [IsActive])
    VALUES (10, N'Camera an ninh', NULL, 1);

    INSERT INTO dbo.[Amenities] ([AmenityID], [AmenityName], [IconURL], [IsActive])
    VALUES (11, N'Thang máy', NULL, 1);

    INSERT INTO dbo.[Amenities] ([AmenityID], [AmenityName], [IconURL], [IsActive])
    VALUES (12, N'Máy nước nóng', NULL, 1);

    SET IDENTITY_INSERT dbo.[Amenities] OFF;


    -- StudentProfiles: 3 seed records

    SET IDENTITY_INSERT dbo.[StudentProfiles] ON;

    INSERT INTO dbo.[StudentProfiles] ([StudentID], [UserID], [UniversityID], [StudentCode], [StudentCardURL], [IsVerified], [VerifiedByUserID], [VerifiedAt], [CreatedAt], [UpdatedAt])
    VALUES (1, 2, NULL, '2415053122319', N'https://res.cloudinary.com/vpbekfo1/image/upload/v1797262782/student01-card.png', 1, 1, DATEADD(DAY, -25, @SeedNow), DATEADD(DAY, -45, @SeedNow), DATEADD(DAY, -5, @SeedNow));

    INSERT INTO dbo.[StudentProfiles] ([StudentID], [UserID], [UniversityID], [StudentCode], [StudentCardURL], [IsVerified], [VerifiedByUserID], [VerifiedAt], [CreatedAt], [UpdatedAt])
    VALUES (2, 3, NULL, '2415053122332', NULL, 1, 1, DATEADD(DAY, -25, @SeedNow), DATEADD(DAY, -45, @SeedNow), DATEADD(DAY, -5, @SeedNow));

    INSERT INTO dbo.[StudentProfiles] ([StudentID], [UserID], [UniversityID], [StudentCode], [StudentCardURL], [IsVerified], [VerifiedByUserID], [VerifiedAt], [CreatedAt], [UpdatedAt])
    VALUES (3, 4, NULL, '2415053122337', NULL, 0, NULL, NULL, DATEADD(DAY, -45, @SeedNow), DATEADD(DAY, -5, @SeedNow));

    SET IDENTITY_INSERT dbo.[StudentProfiles] OFF;


    -- LandlordProfiles: 3 seed records

    SET IDENTITY_INSERT dbo.[LandlordProfiles] ON;

    INSERT INTO dbo.[LandlordProfiles] ([LandlordID], [UserID], [IdentityNumber], [IdentityDocumentURL], [IsVerified], [VerifiedByUserID], [VerifiedAt], [CreatedAt], [UpdatedAt], [AllowPhoneContact])
    VALUES (1, 5, '049206012222', NULL, 1, 1, DATEADD(DAY, -20, @SeedNow), DATEADD(DAY, -45, @SeedNow), DATEADD(DAY, -4, @SeedNow), 1);

    INSERT INTO dbo.[LandlordProfiles] ([LandlordID], [UserID], [IdentityNumber], [IdentityDocumentURL], [IsVerified], [VerifiedByUserID], [VerifiedAt], [CreatedAt], [UpdatedAt], [AllowPhoneContact])
    VALUES (2, 6, '049206012322', NULL, 1, 1, DATEADD(DAY, -20, @SeedNow), DATEADD(DAY, -45, @SeedNow), DATEADD(DAY, -4, @SeedNow), 0);

    INSERT INTO dbo.[LandlordProfiles] ([LandlordID], [UserID], [IdentityNumber], [IdentityDocumentURL], [IsVerified], [VerifiedByUserID], [VerifiedAt], [CreatedAt], [UpdatedAt], [AllowPhoneContact])
    VALUES (3, 7, '049206012121', NULL, 0, NULL, NULL, DATEADD(DAY, -45, @SeedNow), DATEADD(DAY, -4, @SeedNow), 1);

    SET IDENTITY_INSERT dbo.[LandlordProfiles] OFF;


    -- Properties: 6 seed records

    SET IDENTITY_INSERT dbo.[Properties] ON;

    INSERT INTO dbo.[Properties] ([PropertyID], [LandlordID], [PropertyTypeID], [PropertyName], [Description], [ProvinceID], [WardID], [AddressLine], [Latitude], [Longitude], [Status], [CreatedAt], [UpdatedAt])
    VALUES (1, 1, 1, N'Nhà trọ An Bình', N'Dãy phòng gần khu vực trường đại học; địa chỉ, tọa độ là dữ liệu mô phỏng.', 1, 1, N'Đường Nguyễn Lương Bằng - dữ liệu demo', 16.0755, 108.1452, 'ACTIVE', DATEADD(DAY, -40, @SeedNow), DATEADD(DAY, -3, @SeedNow));

    INSERT INTO dbo.[Properties] ([PropertyID], [LandlordID], [PropertyTypeID], [PropertyName], [Description], [ProvinceID], [WardID], [AddressLine], [Latitude], [Longitude], [Status], [CreatedAt], [UpdatedAt])
    VALUES (2, 1, 2, N'Căn hộ mini Hòa Khánh', N'Các căn mini có bếp, ưu tiên sinh viên; dữ liệu minh họa.', 1, 1, N'Đường Tôn Đức Thắng - dữ liệu demo', 16.0706, 108.1481, 'ACTIVE', DATEADD(DAY, -40, @SeedNow), DATEADD(DAY, -3, @SeedNow));

    INSERT INTO dbo.[Properties] ([PropertyID], [LandlordID], [PropertyTypeID], [PropertyName], [Description], [ProvinceID], [WardID], [AddressLine], [Latitude], [Longitude], [Status], [CreatedAt], [UpdatedAt])
    VALUES (3, 2, 1, N'Khu trọ Hòa Minh', N'Phòng đơn và phòng đôi; địa chỉ minh họa.', 1, 2, N'Đường Hồ Tùng Mậu - dữ liệu demo', 16.0656, 108.1758, 'ACTIVE', DATEADD(DAY, -40, @SeedNow), DATEADD(DAY, -3, @SeedNow));

    INSERT INTO dbo.[Properties] ([PropertyID], [LandlordID], [PropertyTypeID], [PropertyName], [Description], [ProvinceID], [WardID], [AddressLine], [Latitude], [Longitude], [Status], [CreatedAt], [UpdatedAt])
    VALUES (4, 2, 2, N'Mini Apartment Hải Châu', N'Căn hộ mini trung tâm; dữ liệu minh họa.', 1, 3, N'Đường Trưng Nữ Vương - dữ liệu demo', 16.0612, 108.221, 'ACTIVE', DATEADD(DAY, -40, @SeedNow), DATEADD(DAY, -3, @SeedNow));

    INSERT INTO dbo.[Properties] ([PropertyID], [LandlordID], [PropertyTypeID], [PropertyName], [Description], [ProvinceID], [WardID], [AddressLine], [Latitude], [Longitude], [Status], [CreatedAt], [UpdatedAt])
    VALUES (5, 3, 1, N'Nhà trọ Biển Xanh', N'Nhà trọ gần khu vực Ngũ Hành Sơn; dữ liệu minh họa.', 1, 4, N'Đường Ngũ Hành Sơn - dữ liệu demo', 16.0231, 108.2469, 'ACTIVE', DATEADD(DAY, -40, @SeedNow), DATEADD(DAY, -3, @SeedNow));

    INSERT INTO dbo.[Properties] ([PropertyID], [LandlordID], [PropertyTypeID], [PropertyName], [Description], [ProvinceID], [WardID], [AddressLine], [Latitude], [Longitude], [Status], [CreatedAt], [UpdatedAt])
    VALUES (6, 3, 3, N'Nhà riêng Hòa Xuân', N'Nhà riêng đang tạm ngừng kinh doanh; dữ liệu minh họa.', 1, 5, N'Đường Võ Chí Công - dữ liệu demo', 16.0151, 108.2236, 'INACTIVE', DATEADD(DAY, -40, @SeedNow), DATEADD(DAY, -3, @SeedNow));

    SET IDENTITY_INSERT dbo.[Properties] OFF;


    -- Rooms: 15 seed records

    SET IDENTITY_INSERT dbo.[Rooms] ON;

    INSERT INTO dbo.[Rooms] ([RoomID], [PropertyID], [RoomNumber], [Title], [Description], [AreaM2], [RentPrice], [DepositAmount], [ElectricityPrice], [WaterPrice], [InternetPrice], [ServiceFee], [ParkingFee], [MaxOccupants], [GenderPreference], [AvailableFrom], [ListingStatus], [AvailabilityStatus], [ViewCount], [ReviewedByUserID], [ReviewedAt], [RejectionReason], [PublishedAt], [CreatedAt], [UpdatedAt])
    VALUES (1, 1, N'A101', N'Phòng 24m² gần Đại học Bách khoa', N'Dữ liệu phòng minh họa để kiểm thử Roomify. Liên hệ chủ trọ để xác nhận thông tin thực tế.', 24, 2200000, 2200000, 3500, 60000, 100000, 50000, 50000, 2, 'ALL', CONVERT(date, DATEADD(DAY, 10, @SeedNow)), 'PUBLISHED', 'RENTED', 93, 1, DATEADD(DAY, -15, @SeedNow), NULL, DATEADD(DAY, -14, @SeedNow), DATEADD(DAY, -39, @SeedNow), DATEADD(DAY, -2, @SeedNow));

    INSERT INTO dbo.[Rooms] ([RoomID], [PropertyID], [RoomNumber], [Title], [Description], [AreaM2], [RentPrice], [DepositAmount], [ElectricityPrice], [WaterPrice], [InternetPrice], [ServiceFee], [ParkingFee], [MaxOccupants], [GenderPreference], [AvailableFrom], [ListingStatus], [AvailabilityStatus], [ViewCount], [ReviewedByUserID], [ReviewedAt], [RejectionReason], [PublishedAt], [CreatedAt], [UpdatedAt])
    VALUES (2, 1, N'A102', N'Phòng 22m² có cửa sổ thoáng mát', N'Dữ liệu phòng minh họa để kiểm thử Roomify. Liên hệ chủ trọ để xác nhận thông tin thực tế.', 22, 2000000, 1000000, 3500, 60000, 100000, 50000, 50000, 2, 'ALL', CONVERT(date, DATEADD(DAY, -35, @SeedNow)), 'PUBLISHED', 'AVAILABLE', 71, 1, DATEADD(DAY, -15, @SeedNow), NULL, DATEADD(DAY, -14, @SeedNow), DATEADD(DAY, -39, @SeedNow), DATEADD(DAY, -2, @SeedNow));

    INSERT INTO dbo.[Rooms] ([RoomID], [PropertyID], [RoomNumber], [Title], [Description], [AreaM2], [RentPrice], [DepositAmount], [ElectricityPrice], [WaterPrice], [InternetPrice], [ServiceFee], [ParkingFee], [MaxOccupants], [GenderPreference], [AvailableFrom], [ListingStatus], [AvailabilityStatus], [ViewCount], [ReviewedByUserID], [ReviewedAt], [RejectionReason], [PublishedAt], [CreatedAt], [UpdatedAt])
    VALUES (3, 1, N'A103', N'Phòng 26m² mới cải tạo, chờ duyệt tin', N'Dữ liệu phòng minh họa để kiểm thử Roomify. Liên hệ chủ trọ để xác nhận thông tin thực tế.', 26, 2500000, 1500000, 3500, 60000, 100000, 50000, 50000, 2, 'ALL', CONVERT(date, DATEADD(DAY, -35, @SeedNow)), 'PENDING', 'AVAILABLE', 0, NULL, NULL, NULL, NULL, DATEADD(DAY, -39, @SeedNow), DATEADD(DAY, -2, @SeedNow));

    INSERT INTO dbo.[Rooms] ([RoomID], [PropertyID], [RoomNumber], [Title], [Description], [AreaM2], [RentPrice], [DepositAmount], [ElectricityPrice], [WaterPrice], [InternetPrice], [ServiceFee], [ParkingFee], [MaxOccupants], [GenderPreference], [AvailableFrom], [ListingStatus], [AvailabilityStatus], [ViewCount], [ReviewedByUserID], [ReviewedAt], [RejectionReason], [PublishedAt], [CreatedAt], [UpdatedAt])
    VALUES (4, 2, N'M201', N'Căn hộ mini 28m² có bếp riêng', N'Dữ liệu phòng minh họa để kiểm thử Roomify. Liên hệ chủ trọ để xác nhận thông tin thực tế.', 28, 3200000, 3200000, 3500, 60000, 100000, 50000, 50000, 2, 'ALL', CONVERT(date, DATEADD(DAY, -35, @SeedNow)), 'PUBLISHED', 'AVAILABLE', 42, 1, DATEADD(DAY, -15, @SeedNow), NULL, DATEADD(DAY, -14, @SeedNow), DATEADD(DAY, -39, @SeedNow), DATEADD(DAY, -2, @SeedNow));

    INSERT INTO dbo.[Rooms] ([RoomID], [PropertyID], [RoomNumber], [Title], [Description], [AreaM2], [RentPrice], [DepositAmount], [ElectricityPrice], [WaterPrice], [InternetPrice], [ServiceFee], [ParkingFee], [MaxOccupants], [GenderPreference], [AvailableFrom], [ListingStatus], [AvailabilityStatus], [ViewCount], [ReviewedByUserID], [ReviewedAt], [RejectionReason], [PublishedAt], [CreatedAt], [UpdatedAt])
    VALUES (5, 2, N'M202', N'Căn hộ mini 30m² - bản nháp', N'Dữ liệu phòng minh họa để kiểm thử Roomify. Liên hệ chủ trọ để xác nhận thông tin thực tế.', 30, 3500000, 3500000, 3500, 60000, 100000, 50000, 50000, 2, 'ALL', CONVERT(date, DATEADD(DAY, -35, @SeedNow)), 'DRAFT', 'AVAILABLE', 0, NULL, NULL, NULL, NULL, DATEADD(DAY, -39, @SeedNow), DATEADD(DAY, -2, @SeedNow));

    INSERT INTO dbo.[Rooms] ([RoomID], [PropertyID], [RoomNumber], [Title], [Description], [AreaM2], [RentPrice], [DepositAmount], [ElectricityPrice], [WaterPrice], [InternetPrice], [ServiceFee], [ParkingFee], [MaxOccupants], [GenderPreference], [AvailableFrom], [ListingStatus], [AvailabilityStatus], [ViewCount], [ReviewedByUserID], [ReviewedAt], [RejectionReason], [PublishedAt], [CreatedAt], [UpdatedAt])
    VALUES (6, 3, N'H101', N'Phòng 18m² có gác gần Hòa Minh', N'Dữ liệu phòng minh họa để kiểm thử Roomify. Liên hệ chủ trọ để xác nhận thông tin thực tế.', 18, 1800000, 900000, 3500, 60000, 100000, 50000, 50000, 2, 'ALL', CONVERT(date, DATEADD(DAY, 10, @SeedNow)), 'PUBLISHED', 'RENTED', 117, 1, DATEADD(DAY, -15, @SeedNow), NULL, DATEADD(DAY, -14, @SeedNow), DATEADD(DAY, -39, @SeedNow), DATEADD(DAY, -2, @SeedNow));

    INSERT INTO dbo.[Rooms] ([RoomID], [PropertyID], [RoomNumber], [Title], [Description], [AreaM2], [RentPrice], [DepositAmount], [ElectricityPrice], [WaterPrice], [InternetPrice], [ServiceFee], [ParkingFee], [MaxOccupants], [GenderPreference], [AvailableFrom], [ListingStatus], [AvailabilityStatus], [ViewCount], [ReviewedByUserID], [ReviewedAt], [RejectionReason], [PublishedAt], [CreatedAt], [UpdatedAt])
    VALUES (7, 3, N'H102', N'Phòng 20m² có điều hòa', N'Dữ liệu phòng minh họa để kiểm thử Roomify. Liên hệ chủ trọ để xác nhận thông tin thực tế.', 20, 2100000, 1000000, 3500, 60000, 100000, 50000, 50000, 2, 'ALL', CONVERT(date, DATEADD(DAY, -35, @SeedNow)), 'PUBLISHED', 'AVAILABLE', 58, 1, DATEADD(DAY, -15, @SeedNow), NULL, DATEADD(DAY, -14, @SeedNow), DATEADD(DAY, -39, @SeedNow), DATEADD(DAY, -2, @SeedNow));

    INSERT INTO dbo.[Rooms] ([RoomID], [PropertyID], [RoomNumber], [Title], [Description], [AreaM2], [RentPrice], [DepositAmount], [ElectricityPrice], [WaterPrice], [InternetPrice], [ServiceFee], [ParkingFee], [MaxOccupants], [GenderPreference], [AvailableFrom], [ListingStatus], [AvailabilityStatus], [ViewCount], [ReviewedByUserID], [ReviewedAt], [RejectionReason], [PublishedAt], [CreatedAt], [UpdatedAt])
    VALUES (8, 3, N'H103', N'Phòng cần cập nhật thông tin - bị từ chối', N'Dữ liệu phòng minh họa để kiểm thử Roomify. Liên hệ chủ trọ để xác nhận thông tin thực tế.', 20, 1900000, 950000, 3500, 60000, 100000, 50000, 50000, 2, 'ALL', CONVERT(date, DATEADD(DAY, -35, @SeedNow)), 'REJECTED', 'AVAILABLE', 11, 1, DATEADD(DAY, -15, @SeedNow), N'Cần bổ sung hình ảnh hoặc mô tả chính xác hơn.', NULL, DATEADD(DAY, -39, @SeedNow), DATEADD(DAY, -2, @SeedNow));

    INSERT INTO dbo.[Rooms] ([RoomID], [PropertyID], [RoomNumber], [Title], [Description], [AreaM2], [RentPrice], [DepositAmount], [ElectricityPrice], [WaterPrice], [InternetPrice], [ServiceFee], [ParkingFee], [MaxOccupants], [GenderPreference], [AvailableFrom], [ListingStatus], [AvailabilityStatus], [ViewCount], [ReviewedByUserID], [ReviewedAt], [RejectionReason], [PublishedAt], [CreatedAt], [UpdatedAt])
    VALUES (9, 4, N'HC301', N'Studio 26m² trung tâm Đà Nẵng', N'Dữ liệu phòng minh họa để kiểm thử Roomify. Liên hệ chủ trọ để xác nhận thông tin thực tế.', 26, 3500000, 2000000, 3500, 60000, 100000, 50000, 50000, 2, 'ALL', CONVERT(date, DATEADD(DAY, -35, @SeedNow)), 'PUBLISHED', 'AVAILABLE', 101, 1, DATEADD(DAY, -15, @SeedNow), NULL, DATEADD(DAY, -14, @SeedNow), DATEADD(DAY, -39, @SeedNow), DATEADD(DAY, -2, @SeedNow));

    INSERT INTO dbo.[Rooms] ([RoomID], [PropertyID], [RoomNumber], [Title], [Description], [AreaM2], [RentPrice], [DepositAmount], [ElectricityPrice], [WaterPrice], [InternetPrice], [ServiceFee], [ParkingFee], [MaxOccupants], [GenderPreference], [AvailableFrom], [ListingStatus], [AvailabilityStatus], [ViewCount], [ReviewedByUserID], [ReviewedAt], [RejectionReason], [PublishedAt], [CreatedAt], [UpdatedAt])
    VALUES (10, 4, N'HC302', N'Studio 29m² tạm ẩn tin', N'Dữ liệu phòng minh họa để kiểm thử Roomify. Liên hệ chủ trọ để xác nhận thông tin thực tế.', 29, 3900000, 2000000, 3500, 60000, 100000, 50000, 50000, 2, 'ALL', CONVERT(date, DATEADD(DAY, -35, @SeedNow)), 'HIDDEN', 'AVAILABLE', 49, NULL, NULL, NULL, NULL, DATEADD(DAY, -39, @SeedNow), DATEADD(DAY, -2, @SeedNow));

    INSERT INTO dbo.[Rooms] ([RoomID], [PropertyID], [RoomNumber], [Title], [Description], [AreaM2], [RentPrice], [DepositAmount], [ElectricityPrice], [WaterPrice], [InternetPrice], [ServiceFee], [ParkingFee], [MaxOccupants], [GenderPreference], [AvailableFrom], [ListingStatus], [AvailabilityStatus], [ViewCount], [ReviewedByUserID], [ReviewedAt], [RejectionReason], [PublishedAt], [CreatedAt], [UpdatedAt])
    VALUES (11, 5, N'BX01', N'Phòng 25m² gần biển có máy giặt', N'Dữ liệu phòng minh họa để kiểm thử Roomify. Liên hệ chủ trọ để xác nhận thông tin thực tế.', 25, 2700000, 1400000, 3500, 60000, 100000, 50000, 50000, 2, 'ALL', CONVERT(date, DATEADD(DAY, 10, @SeedNow)), 'PUBLISHED', 'RENTED', 132, 1, DATEADD(DAY, -15, @SeedNow), NULL, DATEADD(DAY, -14, @SeedNow), DATEADD(DAY, -39, @SeedNow), DATEADD(DAY, -2, @SeedNow));

    INSERT INTO dbo.[Rooms] ([RoomID], [PropertyID], [RoomNumber], [Title], [Description], [AreaM2], [RentPrice], [DepositAmount], [ElectricityPrice], [WaterPrice], [InternetPrice], [ServiceFee], [ParkingFee], [MaxOccupants], [GenderPreference], [AvailableFrom], [ListingStatus], [AvailabilityStatus], [ViewCount], [ReviewedByUserID], [ReviewedAt], [RejectionReason], [PublishedAt], [CreatedAt], [UpdatedAt])
    VALUES (12, 5, N'BX02', N'Phòng 21m² có chỗ đỗ xe', N'Dữ liệu phòng minh họa để kiểm thử Roomify. Liên hệ chủ trọ để xác nhận thông tin thực tế.', 21, 2300000, 1150000, 3500, 60000, 100000, 50000, 50000, 2, 'ALL', CONVERT(date, DATEADD(DAY, 10, @SeedNow)), 'PUBLISHED', 'RESERVED', 65, 1, DATEADD(DAY, -15, @SeedNow), NULL, DATEADD(DAY, -14, @SeedNow), DATEADD(DAY, -39, @SeedNow), DATEADD(DAY, -2, @SeedNow));

    INSERT INTO dbo.[Rooms] ([RoomID], [PropertyID], [RoomNumber], [Title], [Description], [AreaM2], [RentPrice], [DepositAmount], [ElectricityPrice], [WaterPrice], [InternetPrice], [ServiceFee], [ParkingFee], [MaxOccupants], [GenderPreference], [AvailableFrom], [ListingStatus], [AvailabilityStatus], [ViewCount], [ReviewedByUserID], [ReviewedAt], [RejectionReason], [PublishedAt], [CreatedAt], [UpdatedAt])
    VALUES (13, 5, N'BX03', N'Phòng 23m² chờ duyệt bổ sung ảnh', N'Dữ liệu phòng minh họa để kiểm thử Roomify. Liên hệ chủ trọ để xác nhận thông tin thực tế.', 23, 2400000, 1200000, 3500, 60000, 100000, 50000, 50000, 2, 'ALL', CONVERT(date, DATEADD(DAY, -35, @SeedNow)), 'PENDING', 'AVAILABLE', 5, NULL, NULL, NULL, NULL, DATEADD(DAY, -39, @SeedNow), DATEADD(DAY, -2, @SeedNow));

    INSERT INTO dbo.[Rooms] ([RoomID], [PropertyID], [RoomNumber], [Title], [Description], [AreaM2], [RentPrice], [DepositAmount], [ElectricityPrice], [WaterPrice], [InternetPrice], [ServiceFee], [ParkingFee], [MaxOccupants], [GenderPreference], [AvailableFrom], [ListingStatus], [AvailabilityStatus], [ViewCount], [ReviewedByUserID], [ReviewedAt], [RejectionReason], [PublishedAt], [CreatedAt], [UpdatedAt])
    VALUES (14, 6, N'NX01', N'Nhà nhỏ 45m² - khu trọ tạm ngừng', N'Dữ liệu phòng minh họa để kiểm thử Roomify. Liên hệ chủ trọ để xác nhận thông tin thực tế.', 45, 5000000, 2500000, 3500, 60000, 100000, 50000, 50000, 4, 'ALL', CONVERT(date, DATEADD(DAY, -35, @SeedNow)), 'PUBLISHED', 'AVAILABLE', 20, 1, DATEADD(DAY, -15, @SeedNow), NULL, DATEADD(DAY, -14, @SeedNow), DATEADD(DAY, -39, @SeedNow), DATEADD(DAY, -2, @SeedNow));

    INSERT INTO dbo.[Rooms] ([RoomID], [PropertyID], [RoomNumber], [Title], [Description], [AreaM2], [RentPrice], [DepositAmount], [ElectricityPrice], [WaterPrice], [InternetPrice], [ServiceFee], [ParkingFee], [MaxOccupants], [GenderPreference], [AvailableFrom], [ListingStatus], [AvailabilityStatus], [ViewCount], [ReviewedByUserID], [ReviewedAt], [RejectionReason], [PublishedAt], [CreatedAt], [UpdatedAt])
    VALUES (15, 6, N'NX02', N'Nhà nhỏ 50m² đang soạn tin', N'Dữ liệu phòng minh họa để kiểm thử Roomify. Liên hệ chủ trọ để xác nhận thông tin thực tế.', 50, 5500000, 2750000, 3500, 60000, 100000, 50000, 50000, 4, 'ALL', CONVERT(date, DATEADD(DAY, -35, @SeedNow)), 'DRAFT', 'AVAILABLE', 0, NULL, NULL, NULL, NULL, DATEADD(DAY, -39, @SeedNow), DATEADD(DAY, -2, @SeedNow));

    SET IDENTITY_INSERT dbo.[Rooms] OFF;


    -- RoomAmenities: 116 seed records

    INSERT INTO dbo.[RoomAmenities] ([RoomID], [AmenityID])
    VALUES (1, 1);

    INSERT INTO dbo.[RoomAmenities] ([RoomID], [AmenityID])
    VALUES (1, 2);

    INSERT INTO dbo.[RoomAmenities] ([RoomID], [AmenityID])
    VALUES (1, 3);

    INSERT INTO dbo.[RoomAmenities] ([RoomID], [AmenityID])
    VALUES (1, 4);

    INSERT INTO dbo.[RoomAmenities] ([RoomID], [AmenityID])
    VALUES (1, 7);

    INSERT INTO dbo.[RoomAmenities] ([RoomID], [AmenityID])
    VALUES (1, 9);

    INSERT INTO dbo.[RoomAmenities] ([RoomID], [AmenityID])
    VALUES (1, 10);

    INSERT INTO dbo.[RoomAmenities] ([RoomID], [AmenityID])
    VALUES (2, 1);

    INSERT INTO dbo.[RoomAmenities] ([RoomID], [AmenityID])
    VALUES (2, 2);

    INSERT INTO dbo.[RoomAmenities] ([RoomID], [AmenityID])
    VALUES (2, 3);

    INSERT INTO dbo.[RoomAmenities] ([RoomID], [AmenityID])
    VALUES (2, 4);

    INSERT INTO dbo.[RoomAmenities] ([RoomID], [AmenityID])
    VALUES (2, 7);

    INSERT INTO dbo.[RoomAmenities] ([RoomID], [AmenityID])
    VALUES (2, 9);

    INSERT INTO dbo.[RoomAmenities] ([RoomID], [AmenityID])
    VALUES (2, 10);

    INSERT INTO dbo.[RoomAmenities] ([RoomID], [AmenityID])
    VALUES (3, 1);

    INSERT INTO dbo.[RoomAmenities] ([RoomID], [AmenityID])
    VALUES (3, 9);

    INSERT INTO dbo.[RoomAmenities] ([RoomID], [AmenityID])
    VALUES (3, 10);

    INSERT INTO dbo.[RoomAmenities] ([RoomID], [AmenityID])
    VALUES (3, 12);

    INSERT INTO dbo.[RoomAmenities] ([RoomID], [AmenityID])
    VALUES (4, 1);

    INSERT INTO dbo.[RoomAmenities] ([RoomID], [AmenityID])
    VALUES (4, 2);

    INSERT INTO dbo.[RoomAmenities] ([RoomID], [AmenityID])
    VALUES (4, 3);

    INSERT INTO dbo.[RoomAmenities] ([RoomID], [AmenityID])
    VALUES (4, 4);

    INSERT INTO dbo.[RoomAmenities] ([RoomID], [AmenityID])
    VALUES (4, 5);

    INSERT INTO dbo.[RoomAmenities] ([RoomID], [AmenityID])
    VALUES (4, 6);

    INSERT INTO dbo.[RoomAmenities] ([RoomID], [AmenityID])
    VALUES (4, 7);

    INSERT INTO dbo.[RoomAmenities] ([RoomID], [AmenityID])
    VALUES (4, 8);

    INSERT INTO dbo.[RoomAmenities] ([RoomID], [AmenityID])
    VALUES (4, 9);

    INSERT INTO dbo.[RoomAmenities] ([RoomID], [AmenityID])
    VALUES (4, 10);

    INSERT INTO dbo.[RoomAmenities] ([RoomID], [AmenityID])
    VALUES (4, 11);

    INSERT INTO dbo.[RoomAmenities] ([RoomID], [AmenityID])
    VALUES (5, 1);

    INSERT INTO dbo.[RoomAmenities] ([RoomID], [AmenityID])
    VALUES (5, 5);

    INSERT INTO dbo.[RoomAmenities] ([RoomID], [AmenityID])
    VALUES (5, 6);

    INSERT INTO dbo.[RoomAmenities] ([RoomID], [AmenityID])
    VALUES (5, 9);

    INSERT INTO dbo.[RoomAmenities] ([RoomID], [AmenityID])
    VALUES (5, 10);

    INSERT INTO dbo.[RoomAmenities] ([RoomID], [AmenityID])
    VALUES (5, 11);

    INSERT INTO dbo.[RoomAmenities] ([RoomID], [AmenityID])
    VALUES (6, 1);

    INSERT INTO dbo.[RoomAmenities] ([RoomID], [AmenityID])
    VALUES (6, 2);

    INSERT INTO dbo.[RoomAmenities] ([RoomID], [AmenityID])
    VALUES (6, 3);

    INSERT INTO dbo.[RoomAmenities] ([RoomID], [AmenityID])
    VALUES (6, 4);

    INSERT INTO dbo.[RoomAmenities] ([RoomID], [AmenityID])
    VALUES (6, 7);

    INSERT INTO dbo.[RoomAmenities] ([RoomID], [AmenityID])
    VALUES (6, 9);

    INSERT INTO dbo.[RoomAmenities] ([RoomID], [AmenityID])
    VALUES (6, 10);

    INSERT INTO dbo.[RoomAmenities] ([RoomID], [AmenityID])
    VALUES (6, 12);

    INSERT INTO dbo.[RoomAmenities] ([RoomID], [AmenityID])
    VALUES (7, 1);

    INSERT INTO dbo.[RoomAmenities] ([RoomID], [AmenityID])
    VALUES (7, 2);

    INSERT INTO dbo.[RoomAmenities] ([RoomID], [AmenityID])
    VALUES (7, 3);

    INSERT INTO dbo.[RoomAmenities] ([RoomID], [AmenityID])
    VALUES (7, 4);

    INSERT INTO dbo.[RoomAmenities] ([RoomID], [AmenityID])
    VALUES (7, 7);

    INSERT INTO dbo.[RoomAmenities] ([RoomID], [AmenityID])
    VALUES (7, 9);

    INSERT INTO dbo.[RoomAmenities] ([RoomID], [AmenityID])
    VALUES (7, 10);

    INSERT INTO dbo.[RoomAmenities] ([RoomID], [AmenityID])
    VALUES (8, 1);

    INSERT INTO dbo.[RoomAmenities] ([RoomID], [AmenityID])
    VALUES (8, 9);

    INSERT INTO dbo.[RoomAmenities] ([RoomID], [AmenityID])
    VALUES (8, 10);

    INSERT INTO dbo.[RoomAmenities] ([RoomID], [AmenityID])
    VALUES (9, 1);

    INSERT INTO dbo.[RoomAmenities] ([RoomID], [AmenityID])
    VALUES (9, 2);

    INSERT INTO dbo.[RoomAmenities] ([RoomID], [AmenityID])
    VALUES (9, 3);

    INSERT INTO dbo.[RoomAmenities] ([RoomID], [AmenityID])
    VALUES (9, 4);

    INSERT INTO dbo.[RoomAmenities] ([RoomID], [AmenityID])
    VALUES (9, 5);

    INSERT INTO dbo.[RoomAmenities] ([RoomID], [AmenityID])
    VALUES (9, 6);

    INSERT INTO dbo.[RoomAmenities] ([RoomID], [AmenityID])
    VALUES (9, 7);

    INSERT INTO dbo.[RoomAmenities] ([RoomID], [AmenityID])
    VALUES (9, 8);

    INSERT INTO dbo.[RoomAmenities] ([RoomID], [AmenityID])
    VALUES (9, 9);

    INSERT INTO dbo.[RoomAmenities] ([RoomID], [AmenityID])
    VALUES (9, 10);

    INSERT INTO dbo.[RoomAmenities] ([RoomID], [AmenityID])
    VALUES (9, 11);

    INSERT INTO dbo.[RoomAmenities] ([RoomID], [AmenityID])
    VALUES (9, 12);

    INSERT INTO dbo.[RoomAmenities] ([RoomID], [AmenityID])
    VALUES (10, 1);

    INSERT INTO dbo.[RoomAmenities] ([RoomID], [AmenityID])
    VALUES (10, 2);

    INSERT INTO dbo.[RoomAmenities] ([RoomID], [AmenityID])
    VALUES (10, 3);

    INSERT INTO dbo.[RoomAmenities] ([RoomID], [AmenityID])
    VALUES (10, 4);

    INSERT INTO dbo.[RoomAmenities] ([RoomID], [AmenityID])
    VALUES (10, 5);

    INSERT INTO dbo.[RoomAmenities] ([RoomID], [AmenityID])
    VALUES (10, 6);

    INSERT INTO dbo.[RoomAmenities] ([RoomID], [AmenityID])
    VALUES (10, 7);

    INSERT INTO dbo.[RoomAmenities] ([RoomID], [AmenityID])
    VALUES (10, 8);

    INSERT INTO dbo.[RoomAmenities] ([RoomID], [AmenityID])
    VALUES (10, 9);

    INSERT INTO dbo.[RoomAmenities] ([RoomID], [AmenityID])
    VALUES (10, 10);

    INSERT INTO dbo.[RoomAmenities] ([RoomID], [AmenityID])
    VALUES (10, 11);

    INSERT INTO dbo.[RoomAmenities] ([RoomID], [AmenityID])
    VALUES (11, 1);

    INSERT INTO dbo.[RoomAmenities] ([RoomID], [AmenityID])
    VALUES (11, 2);

    INSERT INTO dbo.[RoomAmenities] ([RoomID], [AmenityID])
    VALUES (11, 3);

    INSERT INTO dbo.[RoomAmenities] ([RoomID], [AmenityID])
    VALUES (11, 4);

    INSERT INTO dbo.[RoomAmenities] ([RoomID], [AmenityID])
    VALUES (11, 7);

    INSERT INTO dbo.[RoomAmenities] ([RoomID], [AmenityID])
    VALUES (11, 9);

    INSERT INTO dbo.[RoomAmenities] ([RoomID], [AmenityID])
    VALUES (11, 10);

    INSERT INTO dbo.[RoomAmenities] ([RoomID], [AmenityID])
    VALUES (12, 1);

    INSERT INTO dbo.[RoomAmenities] ([RoomID], [AmenityID])
    VALUES (12, 2);

    INSERT INTO dbo.[RoomAmenities] ([RoomID], [AmenityID])
    VALUES (12, 3);

    INSERT INTO dbo.[RoomAmenities] ([RoomID], [AmenityID])
    VALUES (12, 4);

    INSERT INTO dbo.[RoomAmenities] ([RoomID], [AmenityID])
    VALUES (12, 7);

    INSERT INTO dbo.[RoomAmenities] ([RoomID], [AmenityID])
    VALUES (12, 9);

    INSERT INTO dbo.[RoomAmenities] ([RoomID], [AmenityID])
    VALUES (12, 10);

    INSERT INTO dbo.[RoomAmenities] ([RoomID], [AmenityID])
    VALUES (12, 12);

    INSERT INTO dbo.[RoomAmenities] ([RoomID], [AmenityID])
    VALUES (13, 1);

    INSERT INTO dbo.[RoomAmenities] ([RoomID], [AmenityID])
    VALUES (13, 2);

    INSERT INTO dbo.[RoomAmenities] ([RoomID], [AmenityID])
    VALUES (13, 3);

    INSERT INTO dbo.[RoomAmenities] ([RoomID], [AmenityID])
    VALUES (13, 4);

    INSERT INTO dbo.[RoomAmenities] ([RoomID], [AmenityID])
    VALUES (13, 7);

    INSERT INTO dbo.[RoomAmenities] ([RoomID], [AmenityID])
    VALUES (13, 9);

    INSERT INTO dbo.[RoomAmenities] ([RoomID], [AmenityID])
    VALUES (13, 10);

    INSERT INTO dbo.[RoomAmenities] ([RoomID], [AmenityID])
    VALUES (14, 1);

    INSERT INTO dbo.[RoomAmenities] ([RoomID], [AmenityID])
    VALUES (14, 2);

    INSERT INTO dbo.[RoomAmenities] ([RoomID], [AmenityID])
    VALUES (14, 3);

    INSERT INTO dbo.[RoomAmenities] ([RoomID], [AmenityID])
    VALUES (14, 4);

    INSERT INTO dbo.[RoomAmenities] ([RoomID], [AmenityID])
    VALUES (14, 5);

    INSERT INTO dbo.[RoomAmenities] ([RoomID], [AmenityID])
    VALUES (14, 6);

    INSERT INTO dbo.[RoomAmenities] ([RoomID], [AmenityID])
    VALUES (14, 7);

    INSERT INTO dbo.[RoomAmenities] ([RoomID], [AmenityID])
    VALUES (14, 8);

    INSERT INTO dbo.[RoomAmenities] ([RoomID], [AmenityID])
    VALUES (14, 9);

    INSERT INTO dbo.[RoomAmenities] ([RoomID], [AmenityID])
    VALUES (14, 10);

    INSERT INTO dbo.[RoomAmenities] ([RoomID], [AmenityID])
    VALUES (14, 11);

    INSERT INTO dbo.[RoomAmenities] ([RoomID], [AmenityID])
    VALUES (15, 1);

    INSERT INTO dbo.[RoomAmenities] ([RoomID], [AmenityID])
    VALUES (15, 5);

    INSERT INTO dbo.[RoomAmenities] ([RoomID], [AmenityID])
    VALUES (15, 6);

    INSERT INTO dbo.[RoomAmenities] ([RoomID], [AmenityID])
    VALUES (15, 9);

    INSERT INTO dbo.[RoomAmenities] ([RoomID], [AmenityID])
    VALUES (15, 10);

    INSERT INTO dbo.[RoomAmenities] ([RoomID], [AmenityID])
    VALUES (15, 11);

    INSERT INTO dbo.[RoomAmenities] ([RoomID], [AmenityID])
    VALUES (15, 12);


    -- RoomImages: 24 seed records

    SET IDENTITY_INSERT dbo.[RoomImages] ON;

    INSERT INTO dbo.[RoomImages] ([ImageID], [RoomID], [ImageURL], [PublicId], [IsPrimary], [SortOrder], [CreatedAt])
    VALUES (11, 1, N'https://res.cloudinary.com/vpbekfo1/image/upload/v1797263607/room-a-01.png', NULL, 1, 1, DATEADD(DAY, -24, @SeedNow));

    INSERT INTO dbo.[RoomImages] ([ImageID], [RoomID], [ImageURL], [PublicId], [IsPrimary], [SortOrder], [CreatedAt])
    VALUES (12, 1, N'https://res.cloudinary.com/vpbekfo1/image/upload/v1797263597/room-a-02.png', NULL, 0, 2, DATEADD(DAY, -24, @SeedNow));

    INSERT INTO dbo.[RoomImages] ([ImageID], [RoomID], [ImageURL], [PublicId], [IsPrimary], [SortOrder], [CreatedAt])
    VALUES (21, 2, N'https://res.cloudinary.com/vpbekfo1/image/upload/v1797263786/room-d-01.png', NULL, 1, 1, DATEADD(DAY, -24, @SeedNow));

    INSERT INTO dbo.[RoomImages] ([ImageID], [RoomID], [ImageURL], [PublicId], [IsPrimary], [SortOrder], [CreatedAt])
    VALUES (22, 2, N'https://res.cloudinary.com/vpbekfo1/image/upload/v1797263776/room-d-02.png', NULL, 0, 2, DATEADD(DAY, -24, @SeedNow));

    INSERT INTO dbo.[RoomImages] ([ImageID], [RoomID], [ImageURL], [PublicId], [IsPrimary], [SortOrder], [CreatedAt])
    VALUES (31, 3, N'https://res.cloudinary.com/vpbekfo1/image/upload/v1797263823/room-c-01.png', NULL, 1, 1, DATEADD(DAY, -24, @SeedNow));

    INSERT INTO dbo.[RoomImages] ([ImageID], [RoomID], [ImageURL], [PublicId], [IsPrimary], [SortOrder], [CreatedAt])
    VALUES (41, 4, N'https://res.cloudinary.com/vpbekfo1/image/upload/v1797263858/room-e-01.png', NULL, 1, 1, DATEADD(DAY, -24, @SeedNow));

    INSERT INTO dbo.[RoomImages] ([ImageID], [RoomID], [ImageURL], [PublicId], [IsPrimary], [SortOrder], [CreatedAt])
    VALUES (42, 4, N'https://res.cloudinary.com/vpbekfo1/image/upload/v1797263893/room-e-02.png', NULL, 0, 2, DATEADD(DAY, -24, @SeedNow));

    INSERT INTO dbo.[RoomImages] ([ImageID], [RoomID], [ImageURL], [PublicId], [IsPrimary], [SortOrder], [CreatedAt])
    VALUES (51, 5, N'https://res.cloudinary.com/vpbekfo1/image/upload/v1797263925/room-b-01.png', NULL, 1, 1, DATEADD(DAY, -24, @SeedNow));

    INSERT INTO dbo.[RoomImages] ([ImageID], [RoomID], [ImageURL], [PublicId], [IsPrimary], [SortOrder], [CreatedAt])
    VALUES (61, 6, N'https://res.cloudinary.com/vpbekfo1/image/upload/v1797263952/room-b-04.png', NULL, 1, 1, DATEADD(DAY, -24, @SeedNow));

    INSERT INTO dbo.[RoomImages] ([ImageID], [RoomID], [ImageURL], [PublicId], [IsPrimary], [SortOrder], [CreatedAt])
    VALUES (62, 6, N'https://res.cloudinary.com/vpbekfo1/image/upload/v1797263955/room-b-05.png', NULL, 0, 2, DATEADD(DAY, -24, @SeedNow));

    SET IDENTITY_INSERT dbo.[RoomImages] OFF;


    -- SavedRooms: 9 seed records

    INSERT INTO dbo.[SavedRooms] ([StudentID], [RoomID], [SavedAt])
    VALUES (1, 2, DATEADD(DAY, -9, @SeedNow));

    INSERT INTO dbo.[SavedRooms] ([StudentID], [RoomID], [SavedAt])
    VALUES (1, 4, DATEADD(DAY, -9, @SeedNow));

    INSERT INTO dbo.[SavedRooms] ([StudentID], [RoomID], [SavedAt])
    VALUES (1, 7, DATEADD(DAY, -9, @SeedNow));

    INSERT INTO dbo.[SavedRooms] ([StudentID], [RoomID], [SavedAt])
    VALUES (2, 2, DATEADD(DAY, -9, @SeedNow));

    INSERT INTO dbo.[SavedRooms] ([StudentID], [RoomID], [SavedAt])
    VALUES (2, 9, DATEADD(DAY, -9, @SeedNow));

    INSERT INTO dbo.[SavedRooms] ([StudentID], [RoomID], [SavedAt])
    VALUES (2, 12, DATEADD(DAY, -9, @SeedNow));

    INSERT INTO dbo.[SavedRooms] ([StudentID], [RoomID], [SavedAt])
    VALUES (3, 7, DATEADD(DAY, -9, @SeedNow));

    INSERT INTO dbo.[SavedRooms] ([StudentID], [RoomID], [SavedAt])
    VALUES (3, 9, DATEADD(DAY, -9, @SeedNow));

    INSERT INTO dbo.[SavedRooms] ([StudentID], [RoomID], [SavedAt])
    VALUES (3, 12, DATEADD(DAY, -9, @SeedNow));


    -- RoomViewHistories: 9 seed records

    SET IDENTITY_INSERT dbo.[RoomViewHistories] ON;

    INSERT INTO dbo.[RoomViewHistories] ([RoomViewHistoryID], [StudentID], [RoomID], [FirstViewedAt], [LastViewedAt], [ViewCount])
    VALUES (1, 1, 2, DATEADD(DAY, -20, @SeedNow), DATEADD(DAY, -7, @SeedNow), 3);

    INSERT INTO dbo.[RoomViewHistories] ([RoomViewHistoryID], [StudentID], [RoomID], [FirstViewedAt], [LastViewedAt], [ViewCount])
    VALUES (2, 1, 4, DATEADD(DAY, -20, @SeedNow), DATEADD(DAY, -7, @SeedNow), 2);

    INSERT INTO dbo.[RoomViewHistories] ([RoomViewHistoryID], [StudentID], [RoomID], [FirstViewedAt], [LastViewedAt], [ViewCount])
    VALUES (3, 1, 7, DATEADD(DAY, -20, @SeedNow), DATEADD(DAY, -7, @SeedNow), 1);

    INSERT INTO dbo.[RoomViewHistories] ([RoomViewHistoryID], [StudentID], [RoomID], [FirstViewedAt], [LastViewedAt], [ViewCount])
    VALUES (4, 2, 2, DATEADD(DAY, -20, @SeedNow), DATEADD(DAY, -7, @SeedNow), 3);

    INSERT INTO dbo.[RoomViewHistories] ([RoomViewHistoryID], [StudentID], [RoomID], [FirstViewedAt], [LastViewedAt], [ViewCount])
    VALUES (5, 2, 9, DATEADD(DAY, -20, @SeedNow), DATEADD(DAY, -7, @SeedNow), 4);

    INSERT INTO dbo.[RoomViewHistories] ([RoomViewHistoryID], [StudentID], [RoomID], [FirstViewedAt], [LastViewedAt], [ViewCount])
    VALUES (6, 2, 12, DATEADD(DAY, -20, @SeedNow), DATEADD(DAY, -7, @SeedNow), 2);

    INSERT INTO dbo.[RoomViewHistories] ([RoomViewHistoryID], [StudentID], [RoomID], [FirstViewedAt], [LastViewedAt], [ViewCount])
    VALUES (7, 3, 7, DATEADD(DAY, -20, @SeedNow), DATEADD(DAY, -7, @SeedNow), 1);

    INSERT INTO dbo.[RoomViewHistories] ([RoomViewHistoryID], [StudentID], [RoomID], [FirstViewedAt], [LastViewedAt], [ViewCount])
    VALUES (8, 3, 9, DATEADD(DAY, -20, @SeedNow), DATEADD(DAY, -7, @SeedNow), 2);

    INSERT INTO dbo.[RoomViewHistories] ([RoomViewHistoryID], [StudentID], [RoomID], [FirstViewedAt], [LastViewedAt], [ViewCount])
    VALUES (9, 3, 12, DATEADD(DAY, -20, @SeedNow), DATEADD(DAY, -7, @SeedNow), 4);

    SET IDENTITY_INSERT dbo.[RoomViewHistories] OFF;


    -- ViewingAppointments: 7 seed records

    SET IDENTITY_INSERT dbo.[ViewingAppointments] ON;

    INSERT INTO dbo.[ViewingAppointments] ([AppointmentID], [RoomID], [StudentID], [ScheduledAt], [Note], [Status], [LandlordNote], [RespondedAt], [CreatedAt], [UpdatedAt], [ProposedAt])
    VALUES (1, 2, 1, DATEADD(DAY, 2, @SeedNow), N'Xin đặt lịch xem phòng trong thời gian thuận tiện.', 'CONFIRMED', N'Đã xác nhận, vui lòng đến đúng giờ.', DATEADD(DAY, -3, @SeedNow), DATEADD(DAY, -8, @SeedNow), DATEADD(DAY, -2, @SeedNow), NULL);

    INSERT INTO dbo.[ViewingAppointments] ([AppointmentID], [RoomID], [StudentID], [ScheduledAt], [Note], [Status], [LandlordNote], [RespondedAt], [CreatedAt], [UpdatedAt], [ProposedAt])
    VALUES (2, 7, 2, DATEADD(DAY, 4, @SeedNow), N'Xin đặt lịch xem phòng trong thời gian thuận tiện.', 'PENDING', NULL, NULL, DATEADD(DAY, -8, @SeedNow), DATEADD(DAY, -2, @SeedNow), NULL);

    INSERT INTO dbo.[ViewingAppointments] ([AppointmentID], [RoomID], [StudentID], [ScheduledAt], [Note], [Status], [LandlordNote], [RespondedAt], [CreatedAt], [UpdatedAt], [ProposedAt])
    VALUES (3, 9, 3, DATEADD(DAY, 5, @SeedNow), N'Xin đặt lịch xem phòng trong thời gian thuận tiện.', 'PROPOSED', N'Đề xuất chuyển sang ngày khác.', DATEADD(DAY, -2, @SeedNow), DATEADD(DAY, -8, @SeedNow), DATEADD(DAY, -2, @SeedNow), DATEADD(DAY, 6, @SeedNow));

    INSERT INTO dbo.[ViewingAppointments] ([AppointmentID], [RoomID], [StudentID], [ScheduledAt], [Note], [Status], [LandlordNote], [RespondedAt], [CreatedAt], [UpdatedAt], [ProposedAt])
    VALUES (4, 12, 1, DATEADD(DAY, -2, @SeedNow), N'Xin đặt lịch xem phòng trong thời gian thuận tiện.', 'REJECTED', N'Chủ trọ bận, chưa sắp xếp được lịch.', DATEADD(DAY, -1, @SeedNow), DATEADD(DAY, -20, @SeedNow), DATEADD(DAY, -2, @SeedNow), NULL);

    INSERT INTO dbo.[ViewingAppointments] ([AppointmentID], [RoomID], [StudentID], [ScheduledAt], [Note], [Status], [LandlordNote], [RespondedAt], [CreatedAt], [UpdatedAt], [ProposedAt])
    VALUES (5, 14, 2, DATEADD(DAY, -12, @SeedNow), N'Xin đặt lịch xem phòng trong thời gian thuận tiện.', 'COMPLETED', N'Sinh viên đã xem nhà.', DATEADD(DAY, -10, @SeedNow), DATEADD(DAY, -20, @SeedNow), DATEADD(DAY, -2, @SeedNow), NULL);

    INSERT INTO dbo.[ViewingAppointments] ([AppointmentID], [RoomID], [StudentID], [ScheduledAt], [Note], [Status], [LandlordNote], [RespondedAt], [CreatedAt], [UpdatedAt], [ProposedAt])
    VALUES (6, 2, 3, DATEADD(DAY, 3, @SeedNow), N'Xin đặt lịch xem phòng trong thời gian thuận tiện.', 'CANCELLED', NULL, NULL, DATEADD(DAY, -8, @SeedNow), DATEADD(DAY, -2, @SeedNow), NULL);

    INSERT INTO dbo.[ViewingAppointments] ([AppointmentID], [RoomID], [StudentID], [ScheduledAt], [Note], [Status], [LandlordNote], [RespondedAt], [CreatedAt], [UpdatedAt], [ProposedAt])
    VALUES (7, 4, 2, DATEADD(DAY, 2, @SeedNow), N'Xin đặt lịch xem phòng trong thời gian thuận tiện.', 'CONFIRMED', N'Lịch hẹn đã được xác nhận.', DATEADD(DAY, -1, @SeedNow), DATEADD(DAY, -8, @SeedNow), DATEADD(DAY, -2, @SeedNow), NULL);

    SET IDENTITY_INSERT dbo.[ViewingAppointments] OFF;


    -- ViewingAppointmentHistories: 13 seed records

    SET IDENTITY_INSERT dbo.[ViewingAppointmentHistories] ON;

    INSERT INTO dbo.[ViewingAppointmentHistories] ([AppointmentHistoryID], [AppointmentID], [ActorUserID], [Action], [OldStatus], [NewStatus], [OldScheduledAt], [NewScheduledAt], [Note], [CreatedAt])
    VALUES (1, 1, 2, 'CREATED', NULL, 'PENDING', NULL, DATEADD(DAY, 2, @SeedNow), N'Tạo lịch xem phòng.', DATEADD(DAY, -8, @SeedNow));

    INSERT INTO dbo.[ViewingAppointmentHistories] ([AppointmentHistoryID], [AppointmentID], [ActorUserID], [Action], [OldStatus], [NewStatus], [OldScheduledAt], [NewScheduledAt], [Note], [CreatedAt])
    VALUES (2, 1, 5, 'CONFIRM', 'PENDING', 'CONFIRMED', DATEADD(DAY, 2, @SeedNow), DATEADD(DAY, 2, @SeedNow), N'Đã xác nhận, vui lòng đến đúng giờ.', DATEADD(DAY, -2, @SeedNow));

    INSERT INTO dbo.[ViewingAppointmentHistories] ([AppointmentHistoryID], [AppointmentID], [ActorUserID], [Action], [OldStatus], [NewStatus], [OldScheduledAt], [NewScheduledAt], [Note], [CreatedAt])
    VALUES (3, 2, 3, 'CREATED', NULL, 'PENDING', NULL, DATEADD(DAY, 4, @SeedNow), N'Tạo lịch xem phòng.', DATEADD(DAY, -8, @SeedNow));

    INSERT INTO dbo.[ViewingAppointmentHistories] ([AppointmentHistoryID], [AppointmentID], [ActorUserID], [Action], [OldStatus], [NewStatus], [OldScheduledAt], [NewScheduledAt], [Note], [CreatedAt])
    VALUES (4, 3, 4, 'CREATED', NULL, 'PENDING', NULL, DATEADD(DAY, 5, @SeedNow), N'Tạo lịch xem phòng.', DATEADD(DAY, -8, @SeedNow));

    INSERT INTO dbo.[ViewingAppointmentHistories] ([AppointmentHistoryID], [AppointmentID], [ActorUserID], [Action], [OldStatus], [NewStatus], [OldScheduledAt], [NewScheduledAt], [Note], [CreatedAt])
    VALUES (5, 3, 6, 'PROPOSE', 'PENDING', 'PROPOSED', DATEADD(DAY, 5, @SeedNow), DATEADD(DAY, 6, @SeedNow), N'Đề xuất chuyển sang ngày khác.', DATEADD(DAY, -2, @SeedNow));

    INSERT INTO dbo.[ViewingAppointmentHistories] ([AppointmentHistoryID], [AppointmentID], [ActorUserID], [Action], [OldStatus], [NewStatus], [OldScheduledAt], [NewScheduledAt], [Note], [CreatedAt])
    VALUES (6, 4, 2, 'CREATED', NULL, 'PENDING', NULL, DATEADD(DAY, -2, @SeedNow), N'Tạo lịch xem phòng.', DATEADD(DAY, -20, @SeedNow));

    INSERT INTO dbo.[ViewingAppointmentHistories] ([AppointmentHistoryID], [AppointmentID], [ActorUserID], [Action], [OldStatus], [NewStatus], [OldScheduledAt], [NewScheduledAt], [Note], [CreatedAt])
    VALUES (7, 4, 7, 'REJECT', 'PENDING', 'REJECTED', DATEADD(DAY, -2, @SeedNow), DATEADD(DAY, -2, @SeedNow), N'Chủ trọ bận, chưa sắp xếp được lịch.', DATEADD(DAY, -2, @SeedNow));

    INSERT INTO dbo.[ViewingAppointmentHistories] ([AppointmentHistoryID], [AppointmentID], [ActorUserID], [Action], [OldStatus], [NewStatus], [OldScheduledAt], [NewScheduledAt], [Note], [CreatedAt])
    VALUES (8, 5, 3, 'CREATED', NULL, 'PENDING', NULL, DATEADD(DAY, -12, @SeedNow), N'Tạo lịch xem phòng.', DATEADD(DAY, -20, @SeedNow));

    INSERT INTO dbo.[ViewingAppointmentHistories] ([AppointmentHistoryID], [AppointmentID], [ActorUserID], [Action], [OldStatus], [NewStatus], [OldScheduledAt], [NewScheduledAt], [Note], [CreatedAt])
    VALUES (9, 5, 7, 'COMPLETE', 'PENDING', 'COMPLETED', DATEADD(DAY, -12, @SeedNow), DATEADD(DAY, -12, @SeedNow), N'Sinh viên đã xem nhà.', DATEADD(DAY, -2, @SeedNow));

    INSERT INTO dbo.[ViewingAppointmentHistories] ([AppointmentHistoryID], [AppointmentID], [ActorUserID], [Action], [OldStatus], [NewStatus], [OldScheduledAt], [NewScheduledAt], [Note], [CreatedAt])
    VALUES (10, 6, 4, 'CREATED', NULL, 'PENDING', NULL, DATEADD(DAY, 3, @SeedNow), N'Tạo lịch xem phòng.', DATEADD(DAY, -8, @SeedNow));

    INSERT INTO dbo.[ViewingAppointmentHistories] ([AppointmentHistoryID], [AppointmentID], [ActorUserID], [Action], [OldStatus], [NewStatus], [OldScheduledAt], [NewScheduledAt], [Note], [CreatedAt])
    VALUES (11, 6, 4, 'CANCEL', 'PENDING', 'CANCELLED', DATEADD(DAY, 3, @SeedNow), DATEADD(DAY, 3, @SeedNow), N'Hệ thống cập nhật trạng thái lịch hẹn.', DATEADD(DAY, -2, @SeedNow));

    INSERT INTO dbo.[ViewingAppointmentHistories] ([AppointmentHistoryID], [AppointmentID], [ActorUserID], [Action], [OldStatus], [NewStatus], [OldScheduledAt], [NewScheduledAt], [Note], [CreatedAt])
    VALUES (12, 7, 3, 'CREATED', NULL, 'PENDING', NULL, DATEADD(DAY, 2, @SeedNow), N'Tạo lịch xem phòng.', DATEADD(DAY, -8, @SeedNow));

    INSERT INTO dbo.[ViewingAppointmentHistories] ([AppointmentHistoryID], [AppointmentID], [ActorUserID], [Action], [OldStatus], [NewStatus], [OldScheduledAt], [NewScheduledAt], [Note], [CreatedAt])
    VALUES (13, 7, 5, 'CONFIRM', 'PENDING', 'CONFIRMED', DATEADD(DAY, 2, @SeedNow), DATEADD(DAY, 2, @SeedNow), N'Lịch hẹn đã được xác nhận.', DATEADD(DAY, -2, @SeedNow));

    SET IDENTITY_INSERT dbo.[ViewingAppointmentHistories] OFF;


    -- RentalRequests: 9 seed records

    SET IDENTITY_INSERT dbo.[RentalRequests] ON;

    INSERT INTO dbo.[RentalRequests] ([RentalRequestID], [RoomID], [StudentID], [RequestedMoveInDate], [DurationMonths], [Note], [Status], [LandlordNote], [RespondedAt], [CreatedAt], [UpdatedAt])
    VALUES (1, 1, 1, CONVERT(date, DATEADD(DAY, -100, @SeedNow)), 6, N'Mong muốn thuê dài hạn, có thể chuyển vào theo lịch hẹn.', 'APPROVED', N'Đã kiểm tra hồ sơ và đồng ý yêu cầu thuê.', DATEADD(DAY, -104, @SeedNow), DATEADD(DAY, -105, @SeedNow), DATEADD(DAY, -104, @SeedNow));

    INSERT INTO dbo.[RentalRequests] ([RentalRequestID], [RoomID], [StudentID], [RequestedMoveInDate], [DurationMonths], [Note], [Status], [LandlordNote], [RespondedAt], [CreatedAt], [UpdatedAt])
    VALUES (2, 6, 2, CONVERT(date, DATEADD(DAY, -70, @SeedNow)), 6, N'Mong muốn thuê dài hạn, có thể chuyển vào theo lịch hẹn.', 'APPROVED', N'Đã kiểm tra hồ sơ và đồng ý yêu cầu thuê.', DATEADD(DAY, -78, @SeedNow), DATEADD(DAY, -80, @SeedNow), DATEADD(DAY, -78, @SeedNow));

    INSERT INTO dbo.[RentalRequests] ([RentalRequestID], [RoomID], [StudentID], [RequestedMoveInDate], [DurationMonths], [Note], [Status], [LandlordNote], [RespondedAt], [CreatedAt], [UpdatedAt])
    VALUES (3, 11, 3, CONVERT(date, DATEADD(DAY, -60, @SeedNow)), 12, N'Mong muốn thuê dài hạn, có thể chuyển vào theo lịch hẹn.', 'APPROVED', N'Đã kiểm tra hồ sơ và đồng ý yêu cầu thuê.', DATEADD(DAY, -68, @SeedNow), DATEADD(DAY, -70, @SeedNow), DATEADD(DAY, -68, @SeedNow));

    INSERT INTO dbo.[RentalRequests] ([RentalRequestID], [RoomID], [StudentID], [RequestedMoveInDate], [DurationMonths], [Note], [Status], [LandlordNote], [RespondedAt], [CreatedAt], [UpdatedAt])
    VALUES (4, 4, 2, CONVERT(date, DATEADD(DAY, 3, @SeedNow)), 6, N'Mong muốn thuê dài hạn, có thể chuyển vào theo lịch hẹn.', 'APPROVED', N'Đã kiểm tra hồ sơ và đồng ý yêu cầu thuê.', DATEADD(DAY, -11, @SeedNow), DATEADD(DAY, -12, @SeedNow), DATEADD(DAY, -11, @SeedNow));

    INSERT INTO dbo.[RentalRequests] ([RentalRequestID], [RoomID], [StudentID], [RequestedMoveInDate], [DurationMonths], [Note], [Status], [LandlordNote], [RespondedAt], [CreatedAt], [UpdatedAt])
    VALUES (5, 9, 2, CONVERT(date, DATEADD(DAY, -200, @SeedNow)), 6, N'Mong muốn thuê dài hạn, có thể chuyển vào theo lịch hẹn.', 'APPROVED', N'Đã kiểm tra hồ sơ và đồng ý yêu cầu thuê.', DATEADD(DAY, -208, @SeedNow), DATEADD(DAY, -210, @SeedNow), DATEADD(DAY, -208, @SeedNow));

    INSERT INTO dbo.[RentalRequests] ([RentalRequestID], [RoomID], [StudentID], [RequestedMoveInDate], [DurationMonths], [Note], [Status], [LandlordNote], [RespondedAt], [CreatedAt], [UpdatedAt])
    VALUES (6, 2, 3, CONVERT(date, DATEADD(DAY, 10, @SeedNow)), 12, N'Mong muốn thuê dài hạn, có thể chuyển vào theo lịch hẹn.', 'PENDING', NULL, NULL, DATEADD(DAY, -2, @SeedNow), DATEADD(DAY, -2, @SeedNow));

    INSERT INTO dbo.[RentalRequests] ([RentalRequestID], [RoomID], [StudentID], [RequestedMoveInDate], [DurationMonths], [Note], [Status], [LandlordNote], [RespondedAt], [CreatedAt], [UpdatedAt])
    VALUES (7, 7, 1, CONVERT(date, DATEADD(DAY, 12, @SeedNow)), 6, N'Mong muốn thuê dài hạn, có thể chuyển vào theo lịch hẹn.', 'PENDING', NULL, NULL, DATEADD(DAY, -1, @SeedNow), DATEADD(DAY, -1, @SeedNow));

    INSERT INTO dbo.[RentalRequests] ([RentalRequestID], [RoomID], [StudentID], [RequestedMoveInDate], [DurationMonths], [Note], [Status], [LandlordNote], [RespondedAt], [CreatedAt], [UpdatedAt])
    VALUES (8, 12, 2, CONVERT(date, DATEADD(DAY, 10, @SeedNow)), 12, N'Mong muốn thuê dài hạn, có thể chuyển vào theo lịch hẹn.', 'REJECTED', N'Phòng không đáp ứng nhu cầu đã nêu.', DATEADD(DAY, -10, @SeedNow), DATEADD(DAY, -11, @SeedNow), DATEADD(DAY, -10, @SeedNow));

    INSERT INTO dbo.[RentalRequests] ([RentalRequestID], [RoomID], [StudentID], [RequestedMoveInDate], [DurationMonths], [Note], [Status], [LandlordNote], [RespondedAt], [CreatedAt], [UpdatedAt])
    VALUES (9, 2, 2, CONVERT(date, DATEADD(DAY, -10, @SeedNow)), 6, N'Mong muốn thuê dài hạn, có thể chuyển vào theo lịch hẹn.', 'CANCELLED', NULL, DATEADD(DAY, -18, @SeedNow), DATEADD(DAY, -19, @SeedNow), DATEADD(DAY, -18, @SeedNow));

    SET IDENTITY_INSERT dbo.[RentalRequests] OFF;


    -- RentalContracts: 5 seed records

    SET IDENTITY_INSERT dbo.[RentalContracts] ON;

    INSERT INTO dbo.[RentalContracts] ([ContractID], [RentalRequestID], [ContractCode], [RoomID], [StartDate], [EndDate], [MonthlyRent], [DepositAmount], [Terms], [ContractFileURL], [Status], [CreatedAt], [ActivatedAt], [CompletedAt], [CancelledAt])
    VALUES (1, 1, 'HD-ROOMIFY-0001', 1, CONVERT(date, DATEADD(DAY, -100, @SeedNow)), CONVERT(date, DATEADD(DAY, 80, @SeedNow)), 2200000, 2200000, N'Thuê phòng đúng mục đích; thanh toán đúng hạn; hoàn trả phòng theo thỏa thuận. Nội dung mẫu phục vụ kiểm thử.', NULL, 'ACTIVE', DATEADD(DAY, -103, @SeedNow), DATEADD(DAY, -98, @SeedNow), NULL, NULL);

    INSERT INTO dbo.[RentalContracts] ([ContractID], [RentalRequestID], [ContractCode], [RoomID], [StartDate], [EndDate], [MonthlyRent], [DepositAmount], [Terms], [ContractFileURL], [Status], [CreatedAt], [ActivatedAt], [CompletedAt], [CancelledAt])
    VALUES (2, 2, 'HD-ROOMIFY-0002', 6, CONVERT(date, DATEADD(DAY, -70, @SeedNow)), CONVERT(date, DATEADD(DAY, 105, @SeedNow)), 1800000, 900000, N'Thuê phòng đúng mục đích; thanh toán đúng hạn; hoàn trả phòng theo thỏa thuận. Nội dung mẫu phục vụ kiểm thử.', NULL, 'ACTIVE', DATEADD(DAY, -73, @SeedNow), DATEADD(DAY, -69, @SeedNow), NULL, NULL);

    INSERT INTO dbo.[RentalContracts] ([ContractID], [RentalRequestID], [ContractCode], [RoomID], [StartDate], [EndDate], [MonthlyRent], [DepositAmount], [Terms], [ContractFileURL], [Status], [CreatedAt], [ActivatedAt], [CompletedAt], [CancelledAt])
    VALUES (3, 3, 'HD-ROOMIFY-0003', 11, CONVERT(date, DATEADD(DAY, -60, @SeedNow)), CONVERT(date, DATEADD(DAY, 290, @SeedNow)), 2700000, 1400000, N'Thuê phòng đúng mục đích; thanh toán đúng hạn; hoàn trả phòng theo thỏa thuận. Nội dung mẫu phục vụ kiểm thử.', NULL, 'ACTIVE', DATEADD(DAY, -63, @SeedNow), DATEADD(DAY, -58, @SeedNow), NULL, NULL);

    INSERT INTO dbo.[RentalContracts] ([ContractID], [RentalRequestID], [ContractCode], [RoomID], [StartDate], [EndDate], [MonthlyRent], [DepositAmount], [Terms], [ContractFileURL], [Status], [CreatedAt], [ActivatedAt], [CompletedAt], [CancelledAt])
    VALUES (4, 4, 'HD-ROOMIFY-0004', 4, CONVERT(date, DATEADD(DAY, 3, @SeedNow)), CONVERT(date, DATEADD(DAY, 190, @SeedNow)), 3200000, 3200000, N'Thuê phòng đúng mục đích; thanh toán đúng hạn; hoàn trả phòng theo thỏa thuận. Nội dung mẫu phục vụ kiểm thử.', NULL, 'PENDING', DATEADD(DAY, -9, @SeedNow), NULL, NULL, NULL);

    INSERT INTO dbo.[RentalContracts] ([ContractID], [RentalRequestID], [ContractCode], [RoomID], [StartDate], [EndDate], [MonthlyRent], [DepositAmount], [Terms], [ContractFileURL], [Status], [CreatedAt], [ActivatedAt], [CompletedAt], [CancelledAt])
    VALUES (5, 5, 'HD-ROOMIFY-0005', 9, CONVERT(date, DATEADD(DAY, -200, @SeedNow)), CONVERT(date, DATEADD(DAY, -7, @SeedNow)), 3500000, 2000000, N'Thuê phòng đúng mục đích; thanh toán đúng hạn; hoàn trả phòng theo thỏa thuận. Nội dung mẫu phục vụ kiểm thử.', NULL, 'COMPLETED', DATEADD(DAY, -203, @SeedNow), DATEADD(DAY, -199, @SeedNow), DATEADD(DAY, -5, @SeedNow), NULL);

    SET IDENTITY_INSERT dbo.[RentalContracts] OFF;


    -- Payments: 11 seed records

    SET IDENTITY_INSERT dbo.[Payments] ON;

    INSERT INTO dbo.[Payments] ([PaymentID], [ContractID], [PaymentType], [Amount], [DueDate], [PaymentMethod], [Status], [TransactionReference], [ProofImageURL], [Note], [ConfirmedByUserID], [ConfirmedAt], [PaidAt], [CreatedAt], [UpdatedAt])
    VALUES (1, 1, 'DEPOSIT', 2200000, CONVERT(date, DATEADD(DAY, -95, @SeedNow)), 'BANK_TRANSFER', 'PAID', 'ROOMIFY-DEMO-TX-0001', NULL, N'Dữ liệu thanh toán giả lập phục vụ kiểm thử; không phải giao dịch ngân hàng thật.', 5, DATEADD(DAY, -95, @SeedNow), DATEADD(DAY, -95, @SeedNow), DATEADD(DAY, -99, @SeedNow), DATEADD(DAY, -95, @SeedNow));

    INSERT INTO dbo.[Payments] ([PaymentID], [ContractID], [PaymentType], [Amount], [DueDate], [PaymentMethod], [Status], [TransactionReference], [ProofImageURL], [Note], [ConfirmedByUserID], [ConfirmedAt], [PaidAt], [CreatedAt], [UpdatedAt])
    VALUES (2, 1, 'RENT', 2200000, CONVERT(date, DATEADD(DAY, -11, @SeedNow)), 'BANK_TRANSFER', 'PAID', 'ROOMIFY-DEMO-TX-0002', NULL, N'Dữ liệu thanh toán giả lập phục vụ kiểm thử; không phải giao dịch ngân hàng thật.', 5, DATEADD(DAY, -11, @SeedNow), DATEADD(DAY, -11, @SeedNow), DATEADD(DAY, -15, @SeedNow), DATEADD(DAY, -11, @SeedNow));

    INSERT INTO dbo.[Payments] ([PaymentID], [ContractID], [PaymentType], [Amount], [DueDate], [PaymentMethod], [Status], [TransactionReference], [ProofImageURL], [Note], [ConfirmedByUserID], [ConfirmedAt], [PaidAt], [CreatedAt], [UpdatedAt])
    VALUES (3, 1, 'UTILITY', 320000, CONVERT(date, DATEADD(DAY, 5, @SeedNow)), NULL, 'PENDING', NULL, NULL, N'Dữ liệu thanh toán giả lập phục vụ kiểm thử; không phải giao dịch ngân hàng thật.', NULL, NULL, NULL, DATEADD(DAY, 1, @SeedNow), DATEADD(DAY, 3, @SeedNow));

    INSERT INTO dbo.[Payments] ([PaymentID], [ContractID], [PaymentType], [Amount], [DueDate], [PaymentMethod], [Status], [TransactionReference], [ProofImageURL], [Note], [ConfirmedByUserID], [ConfirmedAt], [PaidAt], [CreatedAt], [UpdatedAt])
    VALUES (4, 2, 'DEPOSIT', 900000, CONVERT(date, DATEADD(DAY, -65, @SeedNow)), 'CASH', 'PAID', 'ROOMIFY-DEMO-TX-0004', NULL, N'Dữ liệu thanh toán giả lập phục vụ kiểm thử; không phải giao dịch ngân hàng thật.', 6, DATEADD(DAY, -65, @SeedNow), DATEADD(DAY, -65, @SeedNow), DATEADD(DAY, -69, @SeedNow), DATEADD(DAY, -65, @SeedNow));

    INSERT INTO dbo.[Payments] ([PaymentID], [ContractID], [PaymentType], [Amount], [DueDate], [PaymentMethod], [Status], [TransactionReference], [ProofImageURL], [Note], [ConfirmedByUserID], [ConfirmedAt], [PaidAt], [CreatedAt], [UpdatedAt])
    VALUES (5, 2, 'RENT', 1800000, CONVERT(date, DATEADD(DAY, 6, @SeedNow)), NULL, 'PENDING', NULL, NULL, N'Dữ liệu thanh toán giả lập phục vụ kiểm thử; không phải giao dịch ngân hàng thật.', NULL, NULL, NULL, DATEADD(DAY, 2, @SeedNow), DATEADD(DAY, 4, @SeedNow));

    INSERT INTO dbo.[Payments] ([PaymentID], [ContractID], [PaymentType], [Amount], [DueDate], [PaymentMethod], [Status], [TransactionReference], [ProofImageURL], [Note], [ConfirmedByUserID], [ConfirmedAt], [PaidAt], [CreatedAt], [UpdatedAt])
    VALUES (6, 3, 'DEPOSIT', 1400000, CONVERT(date, DATEADD(DAY, -52, @SeedNow)), 'BANK_TRANSFER', 'PAID', 'ROOMIFY-DEMO-TX-0006', NULL, N'Dữ liệu thanh toán giả lập phục vụ kiểm thử; không phải giao dịch ngân hàng thật.', 7, DATEADD(DAY, -52, @SeedNow), DATEADD(DAY, -52, @SeedNow), DATEADD(DAY, -56, @SeedNow), DATEADD(DAY, -52, @SeedNow));

    INSERT INTO dbo.[Payments] ([PaymentID], [ContractID], [PaymentType], [Amount], [DueDate], [PaymentMethod], [Status], [TransactionReference], [ProofImageURL], [Note], [ConfirmedByUserID], [ConfirmedAt], [PaidAt], [CreatedAt], [UpdatedAt])
    VALUES (7, 3, 'RENT', 2700000, CONVERT(date, DATEADD(DAY, -5, @SeedNow)), 'BANK_TRANSFER', 'FAILED', NULL, NULL, N'Dữ liệu thanh toán giả lập phục vụ kiểm thử; không phải giao dịch ngân hàng thật.', NULL, NULL, NULL, DATEADD(DAY, -9, @SeedNow), DATEADD(DAY, -7, @SeedNow));

    INSERT INTO dbo.[Payments] ([PaymentID], [ContractID], [PaymentType], [Amount], [DueDate], [PaymentMethod], [Status], [TransactionReference], [ProofImageURL], [Note], [ConfirmedByUserID], [ConfirmedAt], [PaidAt], [CreatedAt], [UpdatedAt])
    VALUES (8, 3, 'RENT', 2700000, CONVERT(date, DATEADD(DAY, 5, @SeedNow)), NULL, 'PENDING', NULL, NULL, N'Dữ liệu thanh toán giả lập phục vụ kiểm thử; không phải giao dịch ngân hàng thật.', NULL, NULL, NULL, DATEADD(DAY, 1, @SeedNow), DATEADD(DAY, 3, @SeedNow));

    INSERT INTO dbo.[Payments] ([PaymentID], [ContractID], [PaymentType], [Amount], [DueDate], [PaymentMethod], [Status], [TransactionReference], [ProofImageURL], [Note], [ConfirmedByUserID], [ConfirmedAt], [PaidAt], [CreatedAt], [UpdatedAt])
    VALUES (9, 4, 'DEPOSIT', 3200000, CONVERT(date, DATEADD(DAY, 3, @SeedNow)), NULL, 'PENDING', NULL, NULL, N'Dữ liệu thanh toán giả lập phục vụ kiểm thử; không phải giao dịch ngân hàng thật.', NULL, NULL, NULL, DATEADD(DAY, -1, @SeedNow), DATEADD(DAY, 1, @SeedNow));

    INSERT INTO dbo.[Payments] ([PaymentID], [ContractID], [PaymentType], [Amount], [DueDate], [PaymentMethod], [Status], [TransactionReference], [ProofImageURL], [Note], [ConfirmedByUserID], [ConfirmedAt], [PaidAt], [CreatedAt], [UpdatedAt])
    VALUES (10, 5, 'RENT', 3500000, CONVERT(date, DATEADD(DAY, -25, @SeedNow)), 'BANK_TRANSFER', 'PAID', 'ROOMIFY-DEMO-TX-0010', NULL, N'Dữ liệu thanh toán giả lập phục vụ kiểm thử; không phải giao dịch ngân hàng thật.', 6, DATEADD(DAY, -25, @SeedNow), DATEADD(DAY, -25, @SeedNow), DATEADD(DAY, -29, @SeedNow), DATEADD(DAY, -25, @SeedNow));

    INSERT INTO dbo.[Payments] ([PaymentID], [ContractID], [PaymentType], [Amount], [DueDate], [PaymentMethod], [Status], [TransactionReference], [ProofImageURL], [Note], [ConfirmedByUserID], [ConfirmedAt], [PaidAt], [CreatedAt], [UpdatedAt])
    VALUES (11, 5, 'UTILITY', 240000, CONVERT(date, DATEADD(DAY, -10, @SeedNow)), NULL, 'CANCELLED', NULL, NULL, N'Dữ liệu thanh toán giả lập phục vụ kiểm thử; không phải giao dịch ngân hàng thật.', NULL, NULL, NULL, DATEADD(DAY, -14, @SeedNow), DATEADD(DAY, -12, @SeedNow));

    SET IDENTITY_INSERT dbo.[Payments] OFF;


    -- Conversations: 5 seed records

    SET IDENTITY_INSERT dbo.[Conversations] ON;

    INSERT INTO dbo.[Conversations] ([ConversationID], [RoomID], [StudentID], [LastMessageAt], [CreatedAt])
    VALUES (1, 2, 1, DATEADD(DAY, -1, @SeedNow), DATEADD(DAY, -15, @SeedNow));

    INSERT INTO dbo.[Conversations] ([ConversationID], [RoomID], [StudentID], [LastMessageAt], [CreatedAt])
    VALUES (2, 7, 2, DATEADD(DAY, -1, @SeedNow), DATEADD(DAY, -15, @SeedNow));

    INSERT INTO dbo.[Conversations] ([ConversationID], [RoomID], [StudentID], [LastMessageAt], [CreatedAt])
    VALUES (3, 9, 3, DATEADD(DAY, -1, @SeedNow), DATEADD(DAY, -15, @SeedNow));

    INSERT INTO dbo.[Conversations] ([ConversationID], [RoomID], [StudentID], [LastMessageAt], [CreatedAt])
    VALUES (4, 12, 1, DATEADD(DAY, -3, @SeedNow), DATEADD(DAY, -15, @SeedNow));

    INSERT INTO dbo.[Conversations] ([ConversationID], [RoomID], [StudentID], [LastMessageAt], [CreatedAt])
    VALUES (5, 4, 2, DATEADD(DAY, -3, @SeedNow), DATEADD(DAY, -15, @SeedNow));

    SET IDENTITY_INSERT dbo.[Conversations] OFF;


    -- Messages: 15 seed records

    SET IDENTITY_INSERT dbo.[Messages] ON;

    INSERT INTO dbo.[Messages] ([MessageID], [ConversationID], [SenderUserID], [Content], [ImageURL], [MessageType], [IsRead], [ReadAt], [SentAt])
    VALUES (1, 1, 2, N'Chào chủ trọ, phòng này còn có thể đến xem không ạ?', NULL, 'TEXT', 1, DATEADD(DAY, -2, @SeedNow), DATEADD(DAY, -3, @SeedNow));

    INSERT INTO dbo.[Messages] ([MessageID], [ConversationID], [SenderUserID], [Content], [ImageURL], [MessageType], [IsRead], [ReadAt], [SentAt])
    VALUES (2, 1, 5, N'Chào bạn, bạn có thể nhắn thời gian dự kiến để xem phòng nhé.', NULL, 'TEXT', 1, DATEADD(DAY, -2, @SeedNow), DATEADD(DAY, -3, @SeedNow));

    INSERT INTO dbo.[Messages] ([MessageID], [ConversationID], [SenderUserID], [Content], [ImageURL], [MessageType], [IsRead], [ReadAt], [SentAt])
    VALUES (3, 1, 2, N'Em cảm ơn, em sẽ sắp xếp lịch xem phòng qua ứng dụng.', NULL, 'TEXT', 0, NULL, DATEADD(DAY, -1, @SeedNow));

    INSERT INTO dbo.[Messages] ([MessageID], [ConversationID], [SenderUserID], [Content], [ImageURL], [MessageType], [IsRead], [ReadAt], [SentAt])
    VALUES (4, 2, 3, N'Chào chủ trọ, phòng này còn có thể đến xem không ạ?', NULL, 'TEXT', 1, DATEADD(DAY, -2, @SeedNow), DATEADD(DAY, -3, @SeedNow));

    INSERT INTO dbo.[Messages] ([MessageID], [ConversationID], [SenderUserID], [Content], [ImageURL], [MessageType], [IsRead], [ReadAt], [SentAt])
    VALUES (5, 2, 6, N'Chào bạn, bạn có thể nhắn thời gian dự kiến để xem phòng nhé.', NULL, 'TEXT', 1, DATEADD(DAY, -2, @SeedNow), DATEADD(DAY, -3, @SeedNow));

    INSERT INTO dbo.[Messages] ([MessageID], [ConversationID], [SenderUserID], [Content], [ImageURL], [MessageType], [IsRead], [ReadAt], [SentAt])
    VALUES (6, 2, 3, N'Em cảm ơn, em sẽ sắp xếp lịch xem phòng qua ứng dụng.', NULL, 'TEXT', 0, NULL, DATEADD(DAY, -1, @SeedNow));

    INSERT INTO dbo.[Messages] ([MessageID], [ConversationID], [SenderUserID], [Content], [ImageURL], [MessageType], [IsRead], [ReadAt], [SentAt])
    VALUES (7, 3, 4, N'Chào chủ trọ, phòng này còn có thể đến xem không ạ?', NULL, 'TEXT', 1, DATEADD(DAY, -2, @SeedNow), DATEADD(DAY, -3, @SeedNow));

    INSERT INTO dbo.[Messages] ([MessageID], [ConversationID], [SenderUserID], [Content], [ImageURL], [MessageType], [IsRead], [ReadAt], [SentAt])
    VALUES (8, 3, 6, N'Chào bạn, bạn có thể nhắn thời gian dự kiến để xem phòng nhé.', NULL, 'TEXT', 1, DATEADD(DAY, -2, @SeedNow), DATEADD(DAY, -3, @SeedNow));

    INSERT INTO dbo.[Messages] ([MessageID], [ConversationID], [SenderUserID], [Content], [ImageURL], [MessageType], [IsRead], [ReadAt], [SentAt])
    VALUES (9, 3, 4, N'Em cảm ơn, em sẽ sắp xếp lịch xem phòng qua ứng dụng.', NULL, 'TEXT', 0, NULL, DATEADD(DAY, -1, @SeedNow));

    INSERT INTO dbo.[Messages] ([MessageID], [ConversationID], [SenderUserID], [Content], [ImageURL], [MessageType], [IsRead], [ReadAt], [SentAt])
    VALUES (10, 4, 2, N'Chào chủ trọ, phòng này còn có thể đến xem không ạ?', NULL, 'TEXT', 1, DATEADD(DAY, -2, @SeedNow), DATEADD(DAY, -3, @SeedNow));

    INSERT INTO dbo.[Messages] ([MessageID], [ConversationID], [SenderUserID], [Content], [ImageURL], [MessageType], [IsRead], [ReadAt], [SentAt])
    VALUES (11, 4, 7, N'Chào bạn, bạn có thể nhắn thời gian dự kiến để xem phòng nhé.', NULL, 'TEXT', 1, DATEADD(DAY, -2, @SeedNow), DATEADD(DAY, -3, @SeedNow));

    INSERT INTO dbo.[Messages] ([MessageID], [ConversationID], [SenderUserID], [Content], [ImageURL], [MessageType], [IsRead], [ReadAt], [SentAt])
    VALUES (12, 4, 2, N'Em cảm ơn, em sẽ sắp xếp lịch xem phòng qua ứng dụng.', NULL, 'TEXT', 1, DATEADD(DAY, -2, @SeedNow), DATEADD(DAY, -3, @SeedNow));

    INSERT INTO dbo.[Messages] ([MessageID], [ConversationID], [SenderUserID], [Content], [ImageURL], [MessageType], [IsRead], [ReadAt], [SentAt])
    VALUES (13, 5, 3, N'Chào chủ trọ, phòng này còn có thể đến xem không ạ?', NULL, 'TEXT', 1, DATEADD(DAY, -2, @SeedNow), DATEADD(DAY, -3, @SeedNow));

    INSERT INTO dbo.[Messages] ([MessageID], [ConversationID], [SenderUserID], [Content], [ImageURL], [MessageType], [IsRead], [ReadAt], [SentAt])
    VALUES (14, 5, 5, N'Chào bạn, bạn có thể nhắn thời gian dự kiến để xem phòng nhé.', NULL, 'TEXT', 1, DATEADD(DAY, -2, @SeedNow), DATEADD(DAY, -3, @SeedNow));

    INSERT INTO dbo.[Messages] ([MessageID], [ConversationID], [SenderUserID], [Content], [ImageURL], [MessageType], [IsRead], [ReadAt], [SentAt])
    VALUES (15, 5, 3, N'Em cảm ơn, em sẽ sắp xếp lịch xem phòng qua ứng dụng.', NULL, 'TEXT', 1, DATEADD(DAY, -2, @SeedNow), DATEADD(DAY, -3, @SeedNow));

    SET IDENTITY_INSERT dbo.[Messages] OFF;


    -- Notifications: 7 seed records

    SET IDENTITY_INSERT dbo.[Notifications] ON;

    INSERT INTO dbo.[Notifications] ([NotificationID], [UserID], [NotificationType], [Title], [Message], [RelatedEntityType], [RelatedEntityID], [IsRead], [ReadAt], [CreatedAt])
    VALUES (1, 5, 'MESSAGE', N'Tin nhắn mới', N'Sinh viên vừa gửi tin nhắn về phòng đang đăng.', 'CONVERSATION', 1, 0, NULL, DATEADD(DAY, -3, @SeedNow));

    INSERT INTO dbo.[Notifications] ([NotificationID], [UserID], [NotificationType], [Title], [Message], [RelatedEntityType], [RelatedEntityID], [IsRead], [ReadAt], [CreatedAt])
    VALUES (2, 6, 'MESSAGE', N'Tin nhắn mới', N'Có tin nhắn mới trong hội thoại với sinh viên.', 'CONVERSATION', 2, 0, NULL, DATEADD(DAY, -3, @SeedNow));

    INSERT INTO dbo.[Notifications] ([NotificationID], [UserID], [NotificationType], [Title], [Message], [RelatedEntityType], [RelatedEntityID], [IsRead], [ReadAt], [CreatedAt])
    VALUES (3, 7, 'MESSAGE', N'Tin nhắn mới', N'Có tin nhắn mới trong hội thoại với sinh viên.', 'CONVERSATION', 3, 0, NULL, DATEADD(DAY, -3, @SeedNow));

    INSERT INTO dbo.[Notifications] ([NotificationID], [UserID], [NotificationType], [Title], [Message], [RelatedEntityType], [RelatedEntityID], [IsRead], [ReadAt], [CreatedAt])
    VALUES (4, 2, 'APPOINTMENT', N'Lịch xem phòng đã xác nhận', N'Chủ trọ đã xác nhận lịch xem phòng.', 'VIEWING_APPOINTMENT', 1, 0, NULL, DATEADD(DAY, -3, @SeedNow));

    INSERT INTO dbo.[Notifications] ([NotificationID], [UserID], [NotificationType], [Title], [Message], [RelatedEntityType], [RelatedEntityID], [IsRead], [ReadAt], [CreatedAt])
    VALUES (5, 3, 'RENTAL_REQUEST', N'Yêu cầu thuê được duyệt', N'Yêu cầu thuê đã được chấp thuận.', 'RENTAL_REQUEST', 2, 1, DATEADD(DAY, -1, @SeedNow), DATEADD(DAY, -3, @SeedNow));

    INSERT INTO dbo.[Notifications] ([NotificationID], [UserID], [NotificationType], [Title], [Message], [RelatedEntityType], [RelatedEntityID], [IsRead], [ReadAt], [CreatedAt])
    VALUES (6, 4, 'PAYMENT', N'Thanh toán đang chờ xử lý', N'Vui lòng kiểm tra khoản thanh toán trong hợp đồng.', 'PAYMENT', 8, 0, NULL, DATEADD(DAY, -3, @SeedNow));

    INSERT INTO dbo.[Notifications] ([NotificationID], [UserID], [NotificationType], [Title], [Message], [RelatedEntityType], [RelatedEntityID], [IsRead], [ReadAt], [CreatedAt])
    VALUES (7, 1, 'REPORT', N'Có báo cáo cần xử lý', N'Hệ thống ghi nhận báo cáo vi phạm mới.', 'REPORT', 1, 0, NULL, DATEADD(DAY, -3, @SeedNow));

    SET IDENTITY_INSERT dbo.[Notifications] OFF;


    -- Reviews: 3 seed records

    SET IDENTITY_INSERT dbo.[Reviews] ON;

    INSERT INTO dbo.[Reviews] ([ReviewID], [ContractID], [Rating], [Comment], [Status], [ModeratedByUserID], [ModeratedAt], [CreatedAt], [UpdatedAt])
    VALUES (1, 1, 5, N'Phòng thoáng, chủ trọ hỗ trợ nhiệt tình.', 'VISIBLE', NULL, NULL, DATEADD(DAY, -5, @SeedNow), DATEADD(DAY, -5, @SeedNow));

    INSERT INTO dbo.[Reviews] ([ReviewID], [ContractID], [Rating], [Comment], [Status], [ModeratedByUserID], [ModeratedAt], [CreatedAt], [UpdatedAt])
    VALUES (2, 2, 4, N'Khu trọ gọn gàng, việc đi lại thuận tiện.', 'VISIBLE', NULL, NULL, DATEADD(DAY, -5, @SeedNow), DATEADD(DAY, -5, @SeedNow));

    INSERT INTO dbo.[Reviews] ([ReviewID], [ContractID], [Rating], [Comment], [Status], [ModeratedByUserID], [ModeratedAt], [CreatedAt], [UpdatedAt])
    VALUES (3, 5, 5, N'Phòng phù hợp mô tả, thủ tục rõ ràng.', 'VISIBLE', NULL, NULL, DATEADD(DAY, -5, @SeedNow), DATEADD(DAY, -5, @SeedNow));

    SET IDENTITY_INSERT dbo.[Reviews] OFF;


    -- Reports: 3 seed records

    SET IDENTITY_INSERT dbo.[Reports] ON;

    INSERT INTO dbo.[Reports] ([ReportID], [ReporterUserID], [RoomID], [Reason], [Description], [Status], [AdminNote], [ResolvedByUserID], [ResolvedAt], [CreatedAt])
    VALUES (1, 3, 2, N'Cần kiểm tra thông tin tiện ích', N'Thông tin tiện ích đăng tải cần đối chiếu với thực tế.', 'OPEN', NULL, NULL, NULL, DATEADD(DAY, -4, @SeedNow));

    INSERT INTO dbo.[Reports] ([ReportID], [ReporterUserID], [RoomID], [Reason], [Description], [Status], [AdminNote], [ResolvedByUserID], [ResolvedAt], [CreatedAt])
    VALUES (2, 2, 7, N'Tin phòng đã được cập nhật', N'Nội dung mô tả cần kiểm tra lại với chủ trọ.', 'RESOLVED', N'Đã đối chiếu dữ liệu và kết thúc xử lý.', 1, DATEADD(DAY, -2, @SeedNow), DATEADD(DAY, -4, @SeedNow));

    INSERT INTO dbo.[Reports] ([ReportID], [ReporterUserID], [RoomID], [Reason], [Description], [Status], [AdminNote], [ResolvedByUserID], [ResolvedAt], [CreatedAt])
    VALUES (3, 4, 9, N'Giá thuê trong tin đăng chưa rõ', N'Báo cáo mẫu để kiểm thử chức năng từ chối báo cáo.', 'REJECTED', N'Không đủ căn cứ xử lý.', 1, DATEADD(DAY, -1, @SeedNow), DATEADD(DAY, -4, @SeedNow));

    SET IDENTITY_INSERT dbo.[Reports] OFF;


    -- Verify referential integrity against actual FK checks and seed expectations.
    IF (SELECT COUNT(*) FROM dbo.Users) <> 7 OR (SELECT COUNT(*) FROM dbo.Roles) <> 3
       OR (SELECT COUNT(*) FROM dbo.StudentProfiles) <> 3
       OR (SELECT COUNT(*) FROM dbo.LandlordProfiles) <> 3
       THROW 50001, N'Seed account counts are incorrect.', 1;
    IF EXISTS (SELECT 1 FROM dbo.RentalContracts rc
               JOIN dbo.RentalRequests rr ON rr.RentalRequestID=rc.RentalRequestID
               WHERE rc.RoomID <> rr.RoomID)
       THROW 50002, N'Contract/request room mismatch.', 1;
    IF EXISTS (SELECT 1 FROM dbo.Rooms r
               WHERE r.AvailabilityStatus='RENTED'
                 AND NOT EXISTS (SELECT 1 FROM dbo.RentalContracts c
                                 WHERE c.RoomID=r.RoomID AND c.Status='ACTIVE'))
       THROW 50003, N'Rented room without active contract.', 1;
    COMMIT TRANSACTION;
    PRINT N'RoomifyDB schema + seed created successfully.';
END TRY
BEGIN CATCH
    IF XACT_STATE() <> 0 ROLLBACK TRANSACTION;
    THROW;
END CATCH;
GO


-- ============================================================================
-- CLOUDINARY IMAGE SLOTS
-- ============================================================================
-- For every dbo.RoomImages.ImageURL you will find a clear marker:
-- __CLOUDINARY_TODO_ROOM_01_01__, __CLOUDINARY_TODO_ROOM_01_02__, etc.
-- To populate after Cloudinary upload, REPLACE the URL in the example below:
--
-- UPDATE dbo.RoomImages
--    SET ImageURL=N'https://res.cloudinary.com/<cloud>/image/upload/<public-id>.jpg',
--        PublicId=N'roomify/rooms/room_01_01'
--  WHERE ImageURL=N'__CLOUDINARY_TODO_ROOM_01_01__';
--
-- Additional lookup for image records still waiting for upload:
-- SELECT ImageID, RoomID, ImageURL FROM dbo.RoomImages
-- WHERE ImageURL LIKE N'__CLOUDINARY_TODO_ROOM_%' ORDER BY RoomID, SortOrder;
--
-- Other optional file/image locations are NULL for future update:
-- dbo.Users.AvatarURL
-- dbo.StudentProfiles.StudentCardURL
-- dbo.LandlordProfiles.IdentityDocumentURL
-- dbo.RentalContracts.ContractFileURL
-- dbo.Payments.ProofImageURL
-- dbo.Amenities.IconURL
-- dbo.Messages.ImageURL (TEXT messages intentionally contain NULL)
--
-- This ensures no fake HTTPS Cloudinary URL is represented as a real photo.
-- ============================================================================
-- CHECK COUNTS
SELECT N'Users' AS [TableName], COUNT(*) AS [Rows] FROM dbo.Users
UNION ALL SELECT N'StudentProfiles',COUNT(*) FROM dbo.StudentProfiles
UNION ALL SELECT N'LandlordProfiles',COUNT(*) FROM dbo.LandlordProfiles
UNION ALL SELECT N'Properties',COUNT(*) FROM dbo.Properties
UNION ALL SELECT N'Rooms',COUNT(*) FROM dbo.Rooms
UNION ALL SELECT N'RoomImages',COUNT(*) FROM dbo.RoomImages
UNION ALL SELECT N'ViewingAppointments',COUNT(*) FROM dbo.ViewingAppointments
UNION ALL SELECT N'RentalRequests',COUNT(*) FROM dbo.RentalRequests
UNION ALL SELECT N'RentalContracts',COUNT(*) FROM dbo.RentalContracts
UNION ALL SELECT N'Payments',COUNT(*) FROM dbo.Payments
UNION ALL SELECT N'Messages',COUNT(*) FROM dbo.Messages
UNION ALL SELECT N'Notifications',COUNT(*) FROM dbo.Notifications
UNION ALL SELECT N'Reviews',COUNT(*) FROM dbo.Reviews
UNION ALL SELECT N'Reports',COUNT(*) FROM dbo.Reports;
GO
-- Inspect accounts by role (hash only; never query/display a plaintext password).
SELECT u.UserID, r.RoleCode, u.FullName, u.Email, u.Status,
       u.EmailVerified, u.MustChangePassword
FROM dbo.Users u JOIN dbo.Roles r ON r.RoleID=u.RoleID ORDER BY u.UserID;
GO
