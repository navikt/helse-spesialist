package no.nav.helse.spesialist.application.tilgangskontroll

@JvmInline
value class AccessToken(
    val value: String,
) {
    override fun toString() = "AccessToken(****)"
}
