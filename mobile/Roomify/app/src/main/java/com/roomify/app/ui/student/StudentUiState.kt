package com.roomify.app.ui.student

/**
 * Các trạng thái hiển thị của màn hình Student.
 *
 * Chỉ phục vụ tầng giao diện.
 * Không thay thế trạng thái nghiệp vụ của Backend.
 */
enum class StudentUiState {

    // Đang tải dữ liệu
    LOADING,

    // Dữ liệu đã được tải thành công
    CONTENT,

    // Tải thành công nhưng không có dữ liệu
    EMPTY,

    // Không thể kết nối mạng
    OFFLINE,

    // Xảy ra lỗi trong quá trình xử lý
    ERROR
}
