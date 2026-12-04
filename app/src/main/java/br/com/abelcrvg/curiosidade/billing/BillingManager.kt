package br.com.abelcrvg.curiosidade.billing

import android.app.Activity
import android.content.Context
import com.android.billingclient.api.AcknowledgePurchaseParams
import com.android.billingclient.api.BillingClient
import com.android.billingclient.api.BillingClientStateListener
import com.android.billingclient.api.BillingFlowParams
import com.android.billingclient.api.BillingResult
import com.android.billingclient.api.ProductDetails
import com.android.billingclient.api.Purchase
import com.android.billingclient.api.PurchasesUpdatedListener
import com.android.billingclient.api.QueryProductDetailsParams
import com.android.billingclient.api.QueryPurchasesParams

/**
 * One subscription, two billing periods. Keep these IDs in sync with the
 * products configured in Google Play Console.
 */
enum class PremiumPlan(
    val productId: String,
    val title: String,
    val fallbackPrice: String,
    val periodLabel: String,
    val description: String,
    val badge: String? = null
) {
    ANNUAL(
        productId = "curiomundo_premium_annual",
        title = "Anual",
        fallbackPrice = "R$ 149,90",
        periodLabel = "/ano",
        description = "Economize 37% em relação ao mensal",
        badge = "MELHOR VALOR"
    ),
    MONTHLY(
        productId = "curiomundo_premium_monthly",
        title = "Mensal",
        fallbackPrice = "R$ 19,90",
        periodLabel = "/mês",
        description = "Cancele quando quiser"
    )
}

/** Display data for a subscription offer loaded from Google Play. */
data class PremiumProduct(
    val plan: PremiumPlan,
    val price: String,
    val trialDays: Int?
)

/**
 * Small wrapper around Google Play Billing. Entitlements are cached in the app
 * preferences by the caller, but Google Play remains the source of truth:
 * every app start asks the store whether an active subscription exists.
 *
 * For a commercial launch you should additionally validate purchase tokens on
 * your backend with the Google Play Developer API before granting access.
 */
class BillingManager(
    context: Context,
    private val onProducts: (List<PremiumProduct>) -> Unit,
    private val onEntitlement: (active: Boolean, known: Boolean) -> Unit,
    private val onStatus: (String?) -> Unit,
    private val onReady: (Boolean) -> Unit
) : PurchasesUpdatedListener {

    private val appContext = context.applicationContext
    private val productIds = PremiumPlan.entries.map { it.productId }.toSet()
    private val detailsByProduct = mutableMapOf<String, ProductDetails>()
    private val offerTokenByProduct = mutableMapOf<String, String>()
    private var pendingPurchase: Pair<Activity, PremiumPlan>? = null
    private var pendingRestore = false
    private var connected = false
    private var closed = false

    private val client: BillingClient = BillingClient.newBuilder(appContext)
        .setListener(this)
        .enablePendingPurchases()
        .build()

    init {
        connect()
    }

    fun purchase(activity: Activity, plan: PremiumPlan) {
        if (closed) return
        if (!connected) {
            pendingPurchase = activity to plan
            onStatus("Conectando à Google Play…")
            connect()
            return
        }
        launchPurchase(activity, plan)
    }

    fun restore() {
        if (closed) return
        if (!connected) {
            pendingRestore = true
            onStatus("Conectando à Google Play…")
            connect()
            return
        }
        queryPurchases(showRestoreMessage = true)
    }

    fun refreshProducts() {
        if (connected) queryProducts()
    }

    fun close() {
        closed = true
        pendingPurchase = null
        if (client.isReady) client.endConnection()
    }

    private fun connect() {
        if (closed || connected) return
        client.startConnection(object : BillingClientStateListener {
            override fun onBillingSetupFinished(result: BillingResult) {
                if (result.responseCode == BillingClient.BillingResponseCode.OK) {
                    connected = true
                    onReady(true)
                    onStatus(null)
                    queryProducts()
                    queryPurchases(showRestoreMessage = false)
                    pendingPurchase?.let { (activity, plan) ->
                        pendingPurchase = null
                        launchPurchase(activity, plan)
                    }
                    if (pendingRestore) {
                        pendingRestore = false
                        queryPurchases(showRestoreMessage = true)
                    }
                } else {
                    connected = false
                    onReady(false)
                    onStatus("Não foi possível conectar à Google Play. Verifique sua conta e tente novamente.")
                }
            }

            override fun onBillingServiceDisconnected() {
                connected = false
                onReady(false)
            }
        })
    }

    private fun queryProducts() {
        val products = PremiumPlan.entries.map { plan ->
            QueryProductDetailsParams.Product.newBuilder()
                .setProductId(plan.productId)
                .setProductType(BillingClient.ProductType.SUBS)
                .build()
        }
        val params = QueryProductDetailsParams.newBuilder().setProductList(products).build()
        client.queryProductDetailsAsync(params) { result, productDetailsList ->
            if (result.responseCode != BillingClient.BillingResponseCode.OK) {
                onStatus("Não foi possível carregar os planos agora. Tente novamente.")
                onProducts(emptyList())
                return@queryProductDetailsAsync
            }
            detailsByProduct.clear()
            offerTokenByProduct.clear()
            val loaded = productDetailsList.mapNotNull { details ->
                val plan = PremiumPlan.entries.firstOrNull { it.productId == details.productId } ?: return@mapNotNull null
                val offer = details.subscriptionOfferDetails?.firstOrNull() ?: return@mapNotNull null
                val phases = offer.pricingPhases.pricingPhaseList
                if (phases.isEmpty()) return@mapNotNull null
                detailsByProduct[plan.productId] = details
                offerTokenByProduct[plan.productId] = offer.offerToken
                val recurring = phases.lastOrNull { it.priceAmountMicros > 0L } ?: phases.last()
                val trial = phases.firstOrNull { it.priceAmountMicros == 0L }
                PremiumProduct(
                    plan = plan,
                    price = recurring.formattedPrice,
                    trialDays = trial?.billingPeriod?.toDays()
                )
            }.sortedBy { if (it.plan == PremiumPlan.ANNUAL) 0 else 1 }
            onProducts(loaded)
        }
    }

    private fun launchPurchase(activity: Activity, plan: PremiumPlan) {
        val details = detailsByProduct[plan.productId]
        val offerToken = offerTokenByProduct[plan.productId]
        if (details == null || offerToken.isNullOrBlank()) {
            onStatus("Este plano ainda não está disponível na loja. Tente novamente em instantes.")
            queryProducts()
            return
        }
        val productParams = BillingFlowParams.ProductDetailsParams.newBuilder()
            .setProductDetails(details)
            .setOfferToken(offerToken)
            .build()
        val params = BillingFlowParams.newBuilder()
            .setProductDetailsParamsList(listOf(productParams))
            .build()
        val result = client.launchBillingFlow(activity, params)
        if (result.responseCode != BillingClient.BillingResponseCode.OK) {
            onStatus("Não foi possível abrir a compra (${result.responseCode}).")
        }
    }

    private fun queryPurchases(showRestoreMessage: Boolean) {
        val params = QueryPurchasesParams.newBuilder()
            .setProductType(BillingClient.ProductType.SUBS)
            .build()
        client.queryPurchasesAsync(params) { result, purchases ->
            if (result.responseCode != BillingClient.BillingResponseCode.OK) {
                if (showRestoreMessage) onStatus("Não foi possível consultar sua assinatura agora.")
                return@queryPurchasesAsync
            }
            val active = purchases.any { purchase ->
                purchase.purchaseState == Purchase.PurchaseState.PURCHASED &&
                    purchase.products.any { it in productIds }
            }
            onEntitlement(active, true)
            if (showRestoreMessage) {
                onStatus(if (active) "Assinatura restaurada com sucesso." else "Nenhuma assinatura ativa encontrada nesta conta.")
            }
        }
    }

    override fun onPurchasesUpdated(result: BillingResult, purchases: MutableList<Purchase>?) {
        when (result.responseCode) {
            BillingClient.BillingResponseCode.OK -> {
                purchases.orEmpty().forEach { purchase ->
                    if (purchase.purchaseState == Purchase.PurchaseState.PURCHASED) {
                        acknowledgeIfNeeded(purchase)
                        if (purchase.products.any { it in productIds }) {
                            onEntitlement(true, true)
                            onStatus("Assinatura ativada. Bom proveito!")
                        }
                    } else if (purchase.purchaseState == Purchase.PurchaseState.PENDING) {
                        onStatus("Pagamento pendente. A assinatura será liberada quando a loja confirmar.")
                    }
                }
            }
            BillingClient.BillingResponseCode.USER_CANCELED -> onStatus(null)
            BillingClient.BillingResponseCode.ITEM_ALREADY_OWNED -> {
                onStatus("Você já possui uma assinatura ativa. Restaurando…")
                queryPurchases(showRestoreMessage = false)
            }
            else -> onStatus("Não foi possível concluir a compra (${result.responseCode}).")
        }
    }

    private fun acknowledgeIfNeeded(purchase: Purchase) {
        if (purchase.isAcknowledged) return
        val params = AcknowledgePurchaseParams.newBuilder()
            .setPurchaseToken(purchase.purchaseToken)
            .build()
        client.acknowledgePurchase(params) { result ->
            if (result.responseCode != BillingClient.BillingResponseCode.OK) {
                onStatus("A compra foi aprovada, mas a confirmação falhou. Reabra o app para tentar novamente.")
            }
        }
    }

    private fun String.toDays(): Int? = when {
        length < 2 -> null
        startsWith("P") && endsWith("D") -> removePrefix("P").removeSuffix("D").toIntOrNull()
        startsWith("P") && endsWith("W") -> removePrefix("P").removeSuffix("W").toIntOrNull()?.times(7)
        else -> null
    }
}
