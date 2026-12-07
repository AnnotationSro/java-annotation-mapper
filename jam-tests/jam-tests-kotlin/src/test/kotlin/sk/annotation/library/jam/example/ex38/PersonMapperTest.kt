package sk.annotation.library.jam.example.ex38

import org.junit.jupiter.api.Assertions.*
import org.junit.jupiter.api.Test
import sk.annotation.library.jam.utils.MapperUtil

class PersonMapperTest {
    private val mapper = MapperUtil.getMapper(PersonMapper::class.java)

    private fun person() = Person("Alice", Address("Main 1"), listOf(Address("Second 2")))

    @Test
    fun subtypeIsUpdatedInPlace() {
        val employee = EmployeeDTO("E-1")

        val result: EmployeeDTO? = mapper.update(person(), employee)

        assertSame(employee, result)
        assertEquals("E-1", employee.employeeNo)
        assertEquals("Alice", employee.name)
        assertEquals("Main 1", employee.home?.street)
        assertEquals(listOf("Second 2"), employee.others?.map { it.street })
    }

    @Test
    fun nullTargetIsCreated() {
        val result = mapper.update<PersonDTO>(person(), null)

        assertEquals("Alice", result?.name)
    }

    @Test
    fun nullSourceKeepsTarget() {
        val employee = EmployeeDTO("E-1")

        assertSame(employee, mapper.update(null, employee))
        assertNull(employee.name)
    }

    @Test
    fun wildcardListIsMapped() {
        assertEquals(listOf("A", "B"), mapper.toDTOs(listOf(Address("A"), Address("B"))).map { it.street })
    }

    @Test
    fun abstractTargetIsCreatedByMapperMethod() {
        val contact = MapperUtil.getMapper(ContactMapper::class.java).update<ContactDTO>(person(), null)

        assertInstanceOf(CompanyContactDTO::class.java, contact)
        assertEquals("Alice", contact?.name)
    }
}
