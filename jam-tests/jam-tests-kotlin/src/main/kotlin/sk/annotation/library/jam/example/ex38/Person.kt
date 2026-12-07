package sk.annotation.library.jam.example.ex38

open class Address(var street: String? = null)

class Person(var name: String? = null, var home: Address? = null, var others: List<Address>? = null)

open class AddressDTO(var street: String? = null)

open class PersonDTO(var name: String? = null, var home: AddressDTO? = null, var others: List<AddressDTO>? = null)

class EmployeeDTO(var employeeNo: String? = null) : PersonDTO()

abstract class ContactDTO(var name: String? = null)

class CompanyContactDTO : ContactDTO()
