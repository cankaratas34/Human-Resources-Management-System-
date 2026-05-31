package com.example.hrms.controller.api;

import com.example.hrms.common.dto.ServiceResponse;
import com.example.hrms.dto.ProjectDto;
import com.example.hrms.dto.ProjectMemberDto;
import com.example.hrms.service.IProjectService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/projects")
@RequiredArgsConstructor
@Tag(name = "Projeler API", description = "Proje yönetimi uçları")
public class ProjectApiController {

    private final IProjectService projectService;

    @GetMapping
    @Operation(summary = "Sayfalı proje listesi (başlık/açıklama filtresi + durum filtresi)")
    public ResponseEntity<ServiceResponse<ProjectDto>> list(
            @PageableDefault(size = 10, sort = "startDate", direction = Sort.Direction.DESC) Pageable pageable,
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false, defaultValue = "ALL") String status) {
        ServiceResponse<ProjectDto> body = projectService.findPage(keyword, status, pageable);
        ApiResponseSupport.attachCurrentUser(body);
        return ResponseEntity.ok(body);
    }

    @PostMapping
    @Operation(summary = "Yeni proje oluştur")
    public ResponseEntity<ServiceResponse<ProjectDto>> create(@RequestBody ProjectDto dto) {
        ServiceResponse<ProjectDto> body = projectService.createProject(dto);
        ApiResponseSupport.attachCurrentUser(body);
        return ResponseEntity.status(body.isSuccessful() ? HttpStatus.CREATED : HttpStatus.BAD_REQUEST).body(body);
    }

    @PutMapping("/{id}")
    @Operation(summary = "Proje güncelle")
    public ResponseEntity<ServiceResponse<ProjectDto>> update(
            @PathVariable Long id,
            @RequestBody ProjectDto dto) {
        ServiceResponse<ProjectDto> body = projectService.updateProject(id, dto);
        ApiResponseSupport.attachCurrentUser(body);
        return ResponseEntity.ok(body);
    }

    @PatchMapping("/{id}/status")
    @Operation(summary = "Proje durumunu güncelle")
    public ResponseEntity<ServiceResponse<ProjectDto>> updateStatus(
            @PathVariable Long id,
            @RequestParam String status) {
        projectService.updateStatus(id, status);
        return ResponseEntity.ok(ServiceResponse.successMessage("Durum güncellendi."));
    }

    @GetMapping("/{id}/members")
    @Operation(summary = "Proje üyelerini listele")
    public ResponseEntity<ServiceResponse<ProjectMemberDto>> members(@PathVariable Long id) {
        ServiceResponse<ProjectMemberDto> body = projectService.getProjectMembers(id);
        return ResponseEntity.ok(body);
    }

    @PostMapping("/{id}/members")
    @Operation(summary = "Projeye üye ekle")
    public ResponseEntity<ServiceResponse<ProjectMemberDto>> addMember(
            @PathVariable Long id,
            @RequestBody ProjectMemberDto dto) {
        ServiceResponse<ProjectMemberDto> body = projectService.addProjectMember(id, dto);
        return ResponseEntity.status(body.isSuccessful() ? HttpStatus.CREATED : HttpStatus.BAD_REQUEST).body(body);
    }

    @DeleteMapping("/{id}/members/{employeeId}")
    @Operation(summary = "Projeden üye kaldır")
    public ResponseEntity<ServiceResponse<ProjectMemberDto>> removeMember(
            @PathVariable Long id,
            @PathVariable Long employeeId) {
        ServiceResponse<ProjectMemberDto> body = projectService.removeProjectMember(id, employeeId);
        return ResponseEntity.ok(body);
    }
}
