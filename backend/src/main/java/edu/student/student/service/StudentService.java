package edu.student.student.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import edu.student.common.BizException;
import edu.student.student.entity.Student;
import edu.student.student.mapper.StudentMapper;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

@Service
public class StudentService {

    private final StudentMapper studentMapper;

    public StudentService(StudentMapper studentMapper) {
        this.studentMapper = studentMapper;
    }

    public IPage<Student> page(int page, int size, String keyword) {
        LambdaQueryWrapper<Student> wrapper = new LambdaQueryWrapper<>();
        if (StringUtils.hasText(keyword)) {
            String kw = keyword.trim();
            wrapper.and(w -> w.like(Student::getStudentNo, kw).or().like(Student::getName, kw));
        }
        wrapper.orderByAsc(Student::getId);
        return studentMapper.selectPage(new Page<>(page, size), wrapper);
    }

    public Student getById(Long id) {
        Student student = studentMapper.selectById(id);
        if (student == null) {
            throw new BizException(404, "学生不存在，id=" + id);
        }
        return student;
    }

    public Student create(Student student) {
        student.setId(null);
        student.setCreateTime(null);
        student.setDeleted(null);
        if (!StringUtils.hasText(student.getGender())) {
            student.setGender("男");
        }
        Long exists = studentMapper.selectCount(new LambdaQueryWrapper<Student>()
                .eq(Student::getStudentNo, student.getStudentNo().trim()));
        if (exists != null && exists > 0) {
            throw new BizException(400, "学号已存在：" + student.getStudentNo());
        }
        student.setStudentNo(student.getStudentNo().trim());
        student.setName(student.getName().trim());
        studentMapper.insert(student);
        return studentMapper.selectById(student.getId());
    }

    public Student update(Long id, Student req) {
        Student existing = getById(id);
        String newNo = req.getStudentNo().trim();
        if (!newNo.equals(existing.getStudentNo())) {
            Long dup = studentMapper.selectCount(new LambdaQueryWrapper<Student>()
                    .eq(Student::getStudentNo, newNo)
                    .ne(Student::getId, id));
            if (dup != null && dup > 0) {
                throw new BizException(400, "学号已被其他学生占用：" + newNo);
            }
        }
        existing.setStudentNo(newNo);
        existing.setName(req.getName().trim());
        existing.setGender(StringUtils.hasText(req.getGender()) ? req.getGender().trim() : "男");
        existing.setGrade(req.getGrade());
        existing.setMajor(req.getMajor());
        existing.setPhone(req.getPhone());
        studentMapper.updateById(existing);
        return studentMapper.selectById(id);
    }

    public void delete(Long id) {
        getById(id);
        studentMapper.deleteById(id);
    }
}
