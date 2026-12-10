package com.labs64.netlicensing

import com.labs64.netlicensing.domain.EntityFactory
import com.labs64.netlicensing.domain.entity.License
import com.labs64.netlicensing.domain.entity.Product
import com.labs64.netlicensing.domain.entity.impl.CountryImpl
import com.labs64.netlicensing.domain.entity.impl.LicenseImpl
import com.labs64.netlicensing.domain.entity.impl.ProductDiscountImpl
import com.labs64.netlicensing.domain.entity.impl.ProductImpl
import com.labs64.netlicensing.domain.entity.impl.TransactionImpl
import com.labs64.netlicensing.domain.vo.Composition
import com.labs64.netlicensing.domain.vo.Currency
import com.labs64.netlicensing.domain.vo.GenericContext
import com.labs64.netlicensing.domain.vo.LicenseType
import com.labs64.netlicensing.domain.vo.LicenseTypeProperties
import com.labs64.netlicensing.domain.vo.LicenseeSecretMode
import com.labs64.netlicensing.domain.vo.LicensingModelProperties
import com.labs64.netlicensing.domain.vo.Money
import com.labs64.netlicensing.domain.vo.PageImpl
import com.labs64.netlicensing.domain.vo.TokenType
import com.labs64.netlicensing.domain.vo.ValidationParameters
import com.labs64.netlicensing.domain.vo.ValidationResult
import com.labs64.netlicensing.exception.ConversionException
import com.labs64.netlicensing.exception.WrongResponseFormatException
import com.labs64.netlicensing.schema.SchemaFunction
import com.labs64.netlicensing.schema.context.InfoEnum
import com.labs64.netlicensing.schema.context.Netlicensing
import com.labs64.netlicensing.support.Xml
import com.labs64.netlicensing.util.DateUtils
import com.labs64.netlicensing.util.PackageUtils
import com.labs64.netlicensing.util.XmlUtils
import org.junit.jupiter.api.Test
import java.math.BigDecimal
import java.util.Date
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertSame
import kotlin.test.assertTrue

class ModelTest {
    private fun parse(xml: String): Netlicensing = XmlUtils.unmarshal(xml)

    @Test
    fun `linked items of a list are attached to their parents`() {
        val response =
            parse(
                Xml.envelope(
                    Xml.item("Product", mapOf("number" to "P001")),
                    Xml.item("ProductModule", mapOf("number" to "M001", "productNumber" to "P001")),
                    Xml.item("LicenseTemplate", mapOf("number" to "T001", "productModuleNumber" to "M001", "licenseType" to "FEATURE")),
                    Xml.item("License", mapOf("number" to "LC1", "licenseTemplateNumber" to "T001", "licenseeNumber" to "L001")),
                    Xml.item("Licensee", mapOf("number" to "L001", "productNumber" to "P001")),
                    Xml.item("FutureType", mapOf("number" to "X")),
                    paging = true,
                ),
            )

        val product = EntityFactory().createPage(response, Product::class.java).content.single()
        val module = product.productModules!!.single()
        assertEquals("M001", module.number)
        assertSame(product, module.product)
        val template = module.licenseTemplates!!.single()
        assertEquals("T001", template.number)
        assertEquals("LC1", template.licenses!!.single().number)
        assertEquals("L001", product.licensees!!.single().number)
    }

    @Test
    fun `entity factory errors`() {
        val factory = EntityFactory()
        assertFailsWith<WrongResponseFormatException> { factory.createPage(null, Product::class.java) }
        assertFailsWith<WrongResponseFormatException> { factory.createPage(Netlicensing(), Product::class.java) }

        val badPrice = parse(Xml.envelope(Xml.item("License", mapOf("number" to "LC1", "price" to "abc"))))
        assertFailsWith<ConversionException> { factory.create(badPrice, License::class.java) }

        val wrongType = parse(Xml.envelope(Xml.item("Product", mapOf("number" to "P001"))))
        assertFailsWith<ConversionException> {
            com.labs64.netlicensing.schema.converter
                .ItemToLicenseConverter()
                .convert(wrongType.items.item[0])
        }
    }

    @Test
    fun `license type and licensing model items`() {
        val response =
            parse(
                Xml.envelope(
                    Xml.item("LicenseType", mapOf("name" to "FEATURE")),
                    Xml.item("LicensingModelProperties", mapOf("name" to "Rental")),
                    paging = true,
                ),
            )
        assertEquals(
            "FEATURE",
            EntityFactory()
                .createPage(response, LicenseTypeProperties::class.java)
                .content
                .single()
                .name,
        )
        assertEquals(
            "Rental",
            EntityFactory()
                .createPage(response, LicensingModelProperties::class.java)
                .content
                .single()
                .name,
        )

        val wrong = response.items.item[0]
        assertFailsWith<ConversionException> {
            com.labs64.netlicensing.schema.converter
                .ItemToLicensingModelPropertiesConverter()
                .convert(wrong)
        }
        assertFailsWith<ConversionException> {
            com.labs64.netlicensing.schema.converter
                .ItemToLicenseTypePropertiesConverter()
                .convert(response.items.item[1])
        }
    }

    @Test
    fun `entity forms and strings`() {
        val product =
            ProductImpl().apply {
                number = "P001"
                name = "A very long product name that is longer than fifty characters"
            }
        product.addProperty("custom", "value")
        product.removeProperty("custom")
        assertEquals(mapOf("number" to listOf("P001"), "name" to listOf(product.name)), product.asRequestForm().asMap())
        assertTrue(product.toString().startsWith("ProductImpl ["))
        assertTrue("number=P001" in product.toString())
        assertTrue("name=A very long product name that is longer than fifty" in product.toString())
        assertFalse("characters" in product.toString())

        val country =
            CountryImpl().apply {
                code = "DE"
                name = "Germany"
                vatPercent = BigDecimal("19")
                isEu = true
            }
        assertEquals("Country [code=DE, name=Germany, vatPercent=19, isEu=true]", country.toString())
        assertEquals("19", country.asRequestForm().asMap()["vatPercent"]!!.single())

        val license =
            LicenseImpl().apply {
                name = "L"
                price = BigDecimal.ONE
                currency = Currency.EUR
                hidden = true
            }
        assertEquals(setOf("name", "hidden"), license.asRequestForm().asMap().keys)
        assertTrue(license.licenseTransactionJoins!!.isEmpty())
        assertTrue(license.licenseProperties!!.isEmpty())

        val transaction = TransactionImpl()
        transaction.dateCreated = null
        assertNotNull(transaction.dateCreated)
        transaction.dateClosed = Date(0)
        assertEquals(0L, transaction.dateClosed!!.time)
        assertTrue(transaction.transactionProperties!!.isEmpty())
    }

    @Test
    fun `product discounts`() {
        val percent =
            ProductDiscountImpl().apply {
                totalPrice = BigDecimal("100.00")
                currency = "EUR"
                stringAmount = "10%"
            }
        assertEquals("100.00;EUR;10%", percent.toString())
        val fix =
            ProductDiscountImpl().apply {
                totalPrice = BigDecimal("50.00")
                currency = "EUR"
                stringAmount = "5.00"
            }
        assertEquals("50.00;EUR;5.00", fix.toString())
        assertNull(fix.amountPercent)
        fix.amountPercent = BigDecimal("3")
        assertNull(fix.amountFix)
        assertTrue(percent < fix)
        assertFailsWith<IllegalArgumentException> { ProductDiscountImpl().stringAmount = "x%" }
        assertEquals("Error", ProductDiscountImpl().stringAmount)

        val product = ProductImpl()
        product.productDiscounts = mutableListOf(percent)
        assertSame(product, percent.product)
        product.productDiscounts = null
        assertTrue(product.productDiscounts!!.isEmpty())
    }

    @Test
    fun `money`() {
        val money = Money.convertPrice("12.50", "EUR")
        assertEquals(BigDecimal("12.50"), money.amount)
        assertEquals("EUR", money.currencyCode)
        assertNull(Money.convertPrice(null, null).amount)
        assertFailsWith<IllegalArgumentException> { Money.convertPrice("abc", "EUR") }
        assertFailsWith<IllegalArgumentException> { Money.convertPrice("1.00", null) }
        assertFailsWith<IllegalArgumentException> { Money.convertPrice("1.00", "XYZ") }
        assertFailsWith<IllegalArgumentException> { Money.convertPrice(null, "EUR") }
    }

    @Test
    fun `enum parsing`() {
        assertEquals(Currency.USD, Currency.parseValue("usd"))
        assertEquals(Currency.NONE, Currency.parseValue(" "))
        assertFailsWith<IllegalArgumentException> { Currency.parseValue("XYZ") }
        assertNull(Currency.parseValueSafe("XYZ"))
        assertEquals(LicenseType.FLOATING, LicenseType.parseValue("floating"))
        assertFailsWith<IllegalArgumentException> { LicenseType.parseValue("NEW") }
        assertEquals(TokenType.APIKEY, TokenType.parseString("apikey"))
        assertNull(TokenType.parseString(null))
        assertEquals(LicenseeSecretMode.CLIENT, LicenseeSecretMode.PREDEFINED.parseString("client"))
        assertEquals(LicenseeSecretMode.PREDEFINED, LicenseeSecretMode.CLIENT.parseString("other"))
        assertEquals("CLIENT", LicenseeSecretMode.CLIENT.toString())
    }

    @Test
    fun `dates are ISO 8601 in UTC`() {
        val calendar = DateUtils.parseDate("2026-12-10T11:00:00+01:00")
        assertEquals("2026-12-10T10:00:00Z", DateUtils.printDate(calendar))
        assertEquals("2026-12-10T10:00:00Z", DateUtils.printDate(DateUtils.parseDate("2026-12-10T10:00:00")))
        assertEquals("2026-12-10T10:00:00Z", DateUtils.printDate(calendar.time))
        assertFailsWith<IllegalArgumentException> { DateUtils.parseDate("yesterday") }
        assertEquals("UTC", DateUtils.getCurrentDate().timeZone.id)
    }

    @Test
    fun `pages`() {
        val page = PageImpl.createInstance(listOf("a", "b"), "1", "2", "3", "6", "true")
        assertEquals(1, page.pageNumber)
        assertEquals(2, page.itemsNumber)
        assertEquals(3, page.totalPages)
        assertEquals(6L, page.totalItems)
        assertEquals(true, page.hasNext())
        assertTrue(page.hasContent())
        assertEquals(listOf("a", "b"), page.toList())
        assertEquals("Page 1 of 3 containing java.lang.String instances", page.toString())

        val fallback = PageImpl.createInstance(listOf<String>(), null, null, null, null, null)
        assertEquals(0, fallback.totalPages)
        assertFalse(fallback.hasContent())
        assertTrue(fallback.toString().endsWith("UNKNOWN instances"))
    }

    @Test
    fun `validation parameters and results`() {
        val params = ValidationParameters()
        params.licenseeSecret = "secret"
        assertEquals("secret", params.licenseeSecret)
        params.licenseeSecret = null
        params.licenseeName = null
        assertTrue(params.licenseeProperties!!.isEmpty())
        params.getProductModuleValidationParameters("M001")!!["x"] = "1"
        assertEquals<Map<String, String>?>(mapOf("x" to "1"), params.parameters!!["M001"])

        val result = ValidationResult()
        result.put("M001", "valid", "true")
        assertEquals("true", result.getProductModuleValidation("M001")!!["valid"]!!.value)
        assertEquals("ValidationResult [ProductModule<M001>{valid=true}]", result.toString())

        val composition = Composition("leaf")
        assertEquals("leaf", composition.toString())
        assertTrue(composition.properties.isEmpty())
        val node =
            Composition().apply {
                put("a", "1")
                put("b", Composition())
            }
        assertEquals("{a=1, b={}}", node.toString())
    }

    @Test
    fun `schema helpers`() {
        val response =
            parse(
                Xml.envelope(
                    Xml.item("Product", mapOf("number" to "P001", "name" to "A b"), listOf(Xml.ListNode("discount"))),
                    Xml.item("Product", mapOf("number" to "P002")),
                ),
            )
        val item = response.items.item[0]
        assertEquals("A+b", SchemaFunction.propertyEncodedValueByName(item.property, "name"))
        assertEquals("v", SchemaFunction.entityPropertyByName(mapOf("Name" to "v"), "name").value)
        assertEquals("", SchemaFunction.entityPropertyByName(emptyMap(), "name").value)
        assertEquals("P002", SchemaFunction.findItemByProperty(response.items, "number", "p002")!!.property[0].value)
        assertNull(SchemaFunction.findItemByProperty(response.items, "number", null))
        assertNull(SchemaFunction.findItemByProperty(response.items, "number", "P999"))
        assertNotNull(SchemaFunction.findListByName(item, "discount"))
        assertNull(SchemaFunction.findListByName(item, "other"))

        val envelope = Netlicensing()
        assertEquals("Infos not provided with the service response.", SchemaFunction.infosToMessage(envelope))
        SchemaFunction.addInfo(envelope, "Id1", InfoEnum.WARNING, "first")
        SchemaFunction.addInfo(envelope, "Id2", InfoEnum.ERROR, "")
        assertEquals("Id1: First, Id2: ", SchemaFunction.infosToMessage(envelope))
        assertEquals(
            "Id2",
            com.labs64.netlicensing.exception
                .ServiceException(400, null, envelope)
                .errorId,
        )
    }

    @Test
    fun `generic context`() {
        val context = GenericContext(String::class.java)
        context
            .setValue("a", "1")
            .setValue(Int::class.java, "2")
            .setValue("x")
            .setValue("n", null)
        assertEquals("1", context.getValue("a"))
        assertEquals("2", context.getValue(Int::class.java))
        assertEquals("x", context.getValue(String::class.java))
        assertTrue(context.containsKey("a"))
        assertTrue(context.containsKey(Int::class.java))
        assertFalse(context.containsKey("n"))
        context
            .setObject("o", 5)
            .setObject(Long::class.java, 6L)
            .setObject(java.util.UUID.randomUUID())
            .setObject(null)
        assertEquals(5, context.getObject("o"))
        assertEquals(6L, context.getObject(Long::class.java))
        assertNull(context.getValue("o"))
        assertNotNull(PackageUtils.getImplementationVersion())
    }
}
