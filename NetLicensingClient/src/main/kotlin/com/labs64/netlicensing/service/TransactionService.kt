package com.labs64.netlicensing.service

import com.labs64.netlicensing.domain.Constants
import com.labs64.netlicensing.domain.entity.Transaction
import com.labs64.netlicensing.domain.vo.Context
import com.labs64.netlicensing.domain.vo.Page
import com.labs64.netlicensing.exception.NetLicensingException
import com.labs64.netlicensing.util.CheckUtils
import jakarta.ws.rs.HttpMethod

/** Transactions: records of sales and of automatic license changes. They cannot be deleted. */
object TransactionService {
    /** Creates a transaction. Use source `SHOP` for transactions you create. */
    @Throws(NetLicensingException::class)
    @JvmStatic
    fun create(
        context: Context,
        transaction: Transaction,
    ): Transaction {
        CheckUtils.paramNotNull(transaction, "transaction")
        return Requests.postItem(
            context,
            Constants.Transaction.ENDPOINT_PATH,
            transaction.asRequestForm(),
            Transaction::class.java,
        )
    }

    /**
     * Returns the transaction with the given number.
     *
     * @throws ServiceException with error id NotFoundException (HTTP 400) when no entity has the given number.
     * @throws MalformedArgumentsException when a number is blank.
     */
    @Throws(NetLicensingException::class)
    @JvmStatic
    fun get(
        context: Context,
        number: String,
    ): Transaction {
        CheckUtils.paramNotEmpty(number, "number")
        return NetLicensingService.get(
            context,
            Requests.path(Constants.Transaction.ENDPOINT_PATH, number),
            HashMap(),
            Transaction::class.java,
        )
    }

    /** Returns one page of transactions; [filter] is optional, for example `page=0;items=50`. */
    @Throws(NetLicensingException::class)
    @JvmStatic
    fun list(
        context: Context,
        filter: String?,
    ): Page<Transaction> =
        NetLicensingService.list(
            context,
            Constants.Transaction.ENDPOINT_PATH,
            Requests.filter(filter),
            Transaction::class.java,
        )

    /**
     * Updates the transaction with the given number.
     *
     * @throws ServiceException with error id NotFoundException (HTTP 400) when no entity has the given number.
     * @throws MalformedArgumentsException when a number is blank.
     */
    @Throws(NetLicensingException::class)
    @JvmStatic
    fun update(
        context: Context,
        number: String,
        transaction: Transaction,
    ): Transaction {
        CheckUtils.paramNotEmpty(number, "number")
        CheckUtils.paramNotNull(transaction, "transaction")
        return Requests.postItem(
            context,
            Requests.path(Constants.Transaction.ENDPOINT_PATH, number),
            transaction.asRequestForm(),
            Transaction::class.java,
        )
    }

    /**
     * Sends the order confirmation e-mail of the transaction to the customer.
     *
     * @throws ServiceException with error id NotFoundException (HTTP 400) when no entity has the given number.
     * @throws MalformedArgumentsException when a number is blank.
     */
    @Throws(NetLicensingException::class)
    @JvmStatic
    fun sendOrderConfirmation(
        context: Context,
        number: String,
    ) {
        CheckUtils.paramNotEmpty(number, "number")
        NetLicensingService.request(
            context,
            HttpMethod.GET,
            Requests.path(Constants.Transaction.ENDPOINT_PATH, number) + "/" +
                Constants.Transaction.ENDPOINT_PATH_SEND_ORDER_CONFIRMATION,
            null,
            null,
        )
    }
}
