package net.mercadosocial.moneda.shared.ui.legacy

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.TextStyle
import androidx.compose.foundation.layout.heightIn
import androidx.compose.ui.semantics.error
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.runtime.remember
import androidx.compose.foundation.layout.Row
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import mes_mobile_app.shared.generated.resources.Res
import mes_mobile_app.shared.generated.resources.back
import mes_mobile_app.shared.generated.resources.bg_node_blob
import mes_mobile_app.shared.generated.resources.hide_password
import mes_mobile_app.shared.generated.resources.ic_visibility
import mes_mobile_app.shared.generated.resources.ic_visibility_off
import mes_mobile_app.shared.generated.resources.img_mes_progress
import mes_mobile_app.shared.generated.resources.open_menu
import mes_mobile_app.shared.generated.resources.show_password
import net.mercadosocial.moneda.theme.AppTheme
import net.mercadosocial.moneda.theme.MesColors
import net.mercadosocial.moneda.theme.MesFonts
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.layout.offset
import androidx.compose.ui.draw.shadow
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsTopHeight

/*
 * The legacy app's styles and shapes as Compose components (design D2 of `ui-legacy-parity`; the full legacy → Compose
 * map is `docs/architecture/09-legacy-ui.md`). Screens use these instead of raw Material components where one exists.
 */

/**
 * Legacy `ButtonMes` (purple pill, League Gothic 24 sp, white, min width 200 dp) or `ButtonMes.Green` (green, black text).
 * [containerColor] replaces the purple, as a `backgroundTint` did (the profile's `red_dark` "Eliminar cuenta").
 */
@Composable
fun MesButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    green: Boolean = false,
    enabled: Boolean = true,
    minWidth: Dp = 200.dp,
    containerColor: Color? = null,
    content: (@Composable RowScope.() -> Unit)? = null,
) {
    Button(
        onClick = onClick,
        enabled = enabled,
        shape = RoundedCornerShape(25.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = containerColor ?: if (green) MesColors.Green else MesColors.Purple,
            contentColor = if (green) Color.Black else Color.White,
            disabledContainerColor = MesColors.GreyDisabled,
            disabledContentColor = Color.White,
        ),
        // AppCompat's button: 2 dp elevation, 4 dp more while pressed (the legacy pills cast a small shadow).
        elevation = ButtonDefaults.buttonElevation(
            defaultElevation = 2.dp,
            pressedElevation = 6.dp,
            focusedElevation = 2.dp,
            hoveredElevation = 2.dp,
            disabledElevation = 0.dp,
        ),
        contentPadding = PaddingValues(horizontal = 25.dp, vertical = 10.dp),
        modifier = modifier.defaultMinSize(minWidth = minWidth),
    ) {
        if (content != null) content() else Text(text, style = MaterialTheme.typography.labelLarge)
    }
}

/**
 * Legacy `ButtonMes.Green` over `bg_button_purple_outline`: no fill, a 2 dp purple pill outline, black League Gothic
 * (the profile's "Cerrar sesión"). Same size and padding as [MesButton].
 */
@Composable
fun MesOutlinedButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    minWidth: Dp = 200.dp,
) {
    OutlinedButton(
        onClick = onClick,
        enabled = enabled,
        shape = RoundedCornerShape(25.dp),
        border = BorderStroke(2.dp, if (enabled) MesColors.Purple else MesColors.GreyDisabled),
        colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.Black, disabledContentColor = MesColors.GreyReadable),
        contentPadding = PaddingValues(horizontal = 25.dp, vertical = 10.dp),
        modifier = modifier.defaultMinSize(minWidth = minWidth),
    ) {
        Text(text, style = MaterialTheme.typography.labelLarge)
    }
}

/** Legacy `BtnEntityInfo` (50 dp orange circle, black icon) and `BtnRRSS` (50 dp purple circle, white icon). */
@Composable
fun CircleIconButton(
    painter: Painter,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    background: Color = MesColors.OrangeMes,
    tint: Color? = Color.Black,
    size: Dp = 50.dp,
    iconPadding: Dp = 12.dp,
) {
    Box(
        modifier = modifier
            .padding(5.dp)
            .size(size)
            .clip(CircleShape)
            .background(background)
            .clickable(role = Role.Button, onClickLabel = contentDescription, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Image(
            painter = painter,
            contentDescription = contentDescription,
            colorFilter = tint?.let { ColorFilter.tint(it) },
            contentScale = ContentScale.Fit,
            modifier = Modifier.padding(iconPadding),
        )
    }
}

/**
 * The detail title band (legacy `tv_entity_name` / `tv_novelty_title`: Comfortaa Bold 22 sp, white, centred, padding 10).
 * Opaque in the primary purple and the first item of the screen's column, scrolling with it (spec `visual-style`).
 */
@Composable
fun MesTitleBand(text: String, modifier: Modifier = Modifier) {
    Text(
        text = text,
        color = Color.White,
        fontFamily = MesFonts.comfortaa,
        fontWeight = FontWeight.Bold,
        fontSize = 22.sp,
        lineHeight = 28.sp,
        textAlign = TextAlign.Center,
        modifier = modifier.fillMaxWidth().background(MesColors.Purple).padding(10.dp),
    )
}

/** Legacy section header of the entity detail: full-width purple band, 17 sp white text, padding 12, start margin 20. */
@Composable
fun SectionBanner(text: String, modifier: Modifier = Modifier) {
    Text(
        text = text,
        color = Color.White,
        style = MaterialTheme.typography.titleMedium,
        modifier = modifier.fillMaxWidth().background(MesColors.Purple).padding(12.dp).padding(start = 20.dp),
    )
}

/** Legacy `green_gradient` (green_extra_light at the top → green_light at the bottom). */
fun Modifier.greenGradientBackground(): Modifier =
    background(Brush.verticalGradient(listOf(MesColors.GreenExtraLight, MesColors.GreenLight)))

/** Legacy `bg_white_corners` (white, 10 dp corners). */
@Composable
fun WhiteCard(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    Column(
        modifier = modifier.clip(RoundedCornerShape(10.dp)).background(Color.White).padding(20.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        content = content,
    )
}

/** Legacy `bg_frame_black_corners` (1 dp black stroke, 10 dp corners), clickable. */
@Composable
fun FramedCard(onClick: () -> Unit, modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .border(BorderStroke(1.dp, Color.Black), RoundedCornerShape(10.dp))
            .clickable(role = Role.Button, onClick = onClick)
            .padding(10.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        content = content,
    )
}

/**
 * The legacy plain `EditText` look (filter search): the system font at 17 sp (`text_large`; the legacy field has no
 * text style), compact, the hint inside, a purple underline, no box.
 */
@Composable
fun UnderlinedTextField(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    modifier: Modifier = Modifier,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    keyboardActions: KeyboardActions = KeyboardActions.Default,
) {
    val style = TextStyle(fontFamily = FontFamily.Default, fontSize = 17.sp)
    BasicTextField(
        value = value,
        onValueChange = onValueChange,
        textStyle = style.copy(color = Color.Black),
        singleLine = true,
        cursorBrush = SolidColor(MesColors.Purple),
        keyboardOptions = keyboardOptions,
        keyboardActions = keyboardActions,
        modifier = modifier,
        decorationBox = { innerField ->
            Column {
                Box(modifier = Modifier.fillMaxWidth().padding(start = 4.dp, top = 8.dp, bottom = 2.dp)) {
                    if (value.isEmpty()) Text(placeholder, style = style, color = MesColors.GreyReadable)
                    innerField()
                }
                Box(Modifier.fillMaxWidth().height(1.5.dp).background(MesColors.Purple))
            }
        },
    )
}

/**
 * The legacy login field (`EditTextAuth` on `bg_frame_grey`): a 1 dp grey frame, square corners, 10 dp padding, the
 * 15 sp text with its hint inside (42 dp high, as the legacy field). The frame turns purple while focused and red
 * with [isError], [supportingText] below it. With [isPassword] it adds the legacy `TextInputLayout` eye that shows or
 * hides the password (a 48 dp target, so that field is 48 dp high, as the legacy one).
 */
@Composable
fun BoxedTextField(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    modifier: Modifier = Modifier,
    isPassword: Boolean = false,
    isError: Boolean = false,
    supportingText: String? = null,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    keyboardActions: KeyboardActions = KeyboardActions.Default,
) {
    var passwordVisible by rememberSaveable { mutableStateOf(false) }
    var focused by remember { mutableStateOf(false) }
    val style = MaterialTheme.typography.bodyLarge
    val frame = when {
        isError -> MaterialTheme.colorScheme.error
        focused -> MesColors.Purple
        else -> MesColors.Grey
    }
    Column(modifier = modifier.fillMaxWidth()) {
        BasicTextField(
            value = value,
            onValueChange = onValueChange,
            textStyle = style.copy(color = Color.Black),
            singleLine = true,
            cursorBrush = SolidColor(MesColors.Purple),
            visualTransformation = if (isPassword && !passwordVisible) PasswordVisualTransformation() else VisualTransformation.None,
            keyboardOptions = keyboardOptions,
            keyboardActions = keyboardActions,
            modifier = Modifier
                .fillMaxWidth()
                .onFocusChanged { focused = it.isFocused }
                .semantics { if (isError) error(supportingText.orEmpty()) },
            decorationBox = { innerField ->
                Row(
                    modifier = Modifier.fillMaxWidth().background(Color.White).border(1.dp, frame),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    // 42 dp as the legacy `EditText` (its font box plus the padding); Compose sizes a single line to the font size.
                    Box(modifier = Modifier.weight(1f).heightIn(min = 42.dp).padding(horizontal = 10.dp), contentAlignment = Alignment.CenterStart) {
                        if (value.isEmpty()) Text(placeholder, style = style, color = MesColors.GreyReadable)
                        innerField()
                    }
                    if (isPassword) {
                        val description = stringResource(if (passwordVisible) Res.string.hide_password else Res.string.show_password)
                        IconButton(onClick = { passwordVisible = !passwordVisible }) {
                            Icon(
                                painter = painterResource(if (passwordVisible) Res.drawable.ic_visibility_off else Res.drawable.ic_visibility),
                                contentDescription = description,
                                tint = MesColors.GreyReadable,
                            )
                        }
                    }
                }
            },
        )
        if (supportingText != null) {
            Text(
                supportingText,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.error,
                modifier = Modifier.padding(start = 10.dp, top = 4.dp),
            )
        }
    }
}

/**
 * Legacy `ProgressMES`: the MES logo (`ic_mes_v3_green`) turning, instead of a circular indicator. The image is padded
 * so that the logo's circle is centred in it, and it turns around that centre; tinted with [color] (the theme's
 * primary by default, so a dark theme only has to define its own primary).
 */
@Composable
fun MesProgress(
    modifier: Modifier = Modifier,
    size: Dp = 64.dp,
    color: Color = MaterialTheme.colorScheme.primary,
) {
    val rotation by rememberInfiniteTransition().animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(tween(1200, easing = LinearEasing), RepeatMode.Restart),
    )
    // Announced as an indeterminate progress, as the circular indicator it replaces.
    Box(modifier = modifier.semantics { progressBarRangeInfo = ProgressBarRangeInfo.Indeterminate }, contentAlignment = Alignment.Center) {
        Image(
            painter = painterResource(Res.drawable.img_mes_progress),
            contentDescription = null,
            colorFilter = ColorFilter.tint(color),
            modifier = Modifier.size(size).rotate(rotation),
        )
    }
}

/**
 * The legacy AppCompat alert dialog: white, small corners, the title in SinkinSans 17 sp, and upper-case purple text
 * buttons ("ATRÁS"). As wide as the screen less 26 dp on each side (AppCompat's dialog inset; Material 3's dialog
 * wraps its content; portrait phones only were checked: the width is not capped in landscape). [text] may hold any
 * content (fields, lists).
 */
@Composable
fun MesAlertDialog(
    onDismissRequest: () -> Unit,
    confirmText: String? = null,
    onConfirm: () -> Unit = {},
    confirmEnabled: Boolean = true,
    dismissText: String? = null,
    onDismiss: () -> Unit = onDismissRequest,
    title: String? = null,
    /** Replaces the confirm button when it needs its own state (built inside the dialog's window). */
    confirmContent: (@Composable () -> Unit)? = null,
    text: @Composable () -> Unit = {},
) {
    AlertDialog(
        onDismissRequest = onDismissRequest,
        title = title?.let { { Text(it, style = MaterialTheme.typography.titleMedium, color = Color.Black) } },
        text = text,
        confirmButton = {
            when {
                confirmContent != null -> confirmContent()
                confirmText != null -> MesDialogButton(confirmText, onConfirm, confirmEnabled)
            }
        },
        dismissButton = dismissText?.let { { MesDialogButton(it, onDismiss) } },
        shape = RoundedCornerShape(2.dp),
        containerColor = Color.White,
        textContentColor = Color.Black,
        properties = DialogProperties(usePlatformDefaultWidth = false),
        modifier = Modifier.padding(horizontal = 26.dp).fillMaxWidth(),
    )
}

/** A legacy dialog button: upper case, bold, purple (grey when disabled). */
@Composable
fun MesDialogButton(text: String, onClick: () -> Unit, enabled: Boolean = true) {
    TextButton(onClick = onClick, enabled = enabled) {
        Text(
            text.uppercase(),
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Bold,
            color = if (enabled) MesColors.Purple else MesColors.GreyReadable,
        )
    }
}

/** The legacy toolbar's height (`?attr/actionBarSize`): 56 dp, not Material 3's 64. */
val LegacyToolbarHeight = 56.dp

/** What the legacy toolbar's navigation button does: open the drawer (or close it, as an arrow), go back, or nothing. */
enum class TopBarNavigation { None, Menu, Back }

/** The legacy toolbar (`toolbar.xml`): purple, the title in League Gothic, white icons. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MesTopBar(
    title: String,
    navigation: TopBarNavigation = TopBarNavigation.None,
    onNavigation: () -> Unit = {},
    actions: @Composable RowScope.() -> Unit = {},
) {
    Column {
        StatusBarStrip()
        TopAppBar(
            // The legacy title starts at 72 dp after a navigation icon (`contentInsetStartWithNavigation`); Material's at 56.
            title = {
                Text(
                    title,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = if (navigation != TopBarNavigation.None) Modifier.padding(start = 16.dp) else Modifier,
                )
            },
            navigationIcon = {
                when (navigation) {
                    TopBarNavigation.Back -> IconButton(onClick = onNavigation) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(Res.string.back))
                    }
                    TopBarNavigation.Menu -> IconButton(onClick = onNavigation) {
                        Icon(Icons.Filled.Menu, contentDescription = stringResource(Res.string.open_menu))
                    }
                    TopBarNavigation.None -> Unit
                }
            },
            actions = actions,
            colors = TopAppBarDefaults.topAppBarColors(
                containerColor = MesColors.Purple,
                titleContentColor = Color.White,
                navigationIconContentColor = Color.White,
                actionIconContentColor = Color.White,
            ),
            expandedHeight = LegacyToolbarHeight,
            windowInsets = TopAppBarDefaults.windowInsets.only(WindowInsetsSides.Horizontal),
        )
    }
}

/**
 * The legacy status bar (`colorPrimaryDark`): a `PurpleDark` strip as tall as the status bar, above every toolbar.
 * Drawn by the app (edge to edge on Android 15 and on iOS, where the system no longer colours it).
 */
@Composable
fun StatusBarStrip() {
    Spacer(Modifier.fillMaxWidth().windowInsetsTopHeight(WindowInsets.statusBars).background(MesColors.PurpleDark))
}

/**
 * Legacy `row_mes_item`: the node's name in capitals (20 sp) on the MES blob (`bg_logo_mes_green`), grey and
 * green when selected. The name is black, not the legacy white (design D9: white had 2.85:1 on grey, 2.26:1 on green). The blob is the text plus 10 dp, never smaller than its nine-patch (145 × 48 dp): 50 dp high
 * for one line, as the legacy one.
 */
@Composable
fun NodeButton(name: String, onClick: () -> Unit, modifier: Modifier = Modifier, selected: Boolean = false) {
    Box(
        modifier = modifier
            .padding(10.dp)
            .semantics { this.selected = selected }
            .clickable(role = Role.Button, onClick = onClick)
            .defaultMinSize(minWidth = 145.dp, minHeight = 48.dp),
        contentAlignment = Alignment.Center,
    ) {
        Image(
            painter = painterResource(Res.drawable.bg_node_blob),
            contentDescription = null,
            colorFilter = ColorFilter.tint(if (selected) MesColors.Green else MesColors.GreyUnselected),
            contentScale = ContentScale.FillBounds,
            modifier = Modifier.matchParentSize(),
        )
        Text(
            text = name.uppercase(),
            color = Color.Black,
            style = MaterialTheme.typography.bodyLarge.copy(fontSize = 20.sp, lineHeight = 25.sp),
            textAlign = TextAlign.Center,
            // 12.5 dp, not 10: Android pads a SinkinSans line to its glyph box (see `appTypography`).
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 12.5.dp),
        )
    }
}

/**
 * The AppCompat `SwitchCompat` look of the legacy filter (Material 3's switch is much larger): a 34 × 14 dp track
 * and a 20 dp thumb, purple when on. Display only: the whole row is the toggle.
 */
@Composable
fun LegacySwitch(checked: Boolean, modifier: Modifier = Modifier) {
    val offset by animateDpAsState(if (checked) 16.dp else 0.dp)
    Box(modifier = modifier.size(width = 38.dp, height = 24.dp), contentAlignment = Alignment.CenterStart) {
        Box(
            Modifier
                .padding(horizontal = 2.dp)
                .size(width = 34.dp, height = 14.dp)
                .clip(RoundedCornerShape(7.dp))
                .background(if (checked) MesColors.Purple.copy(alpha = 0.5f) else Color.Black.copy(alpha = 0.38f)),
        )
        Box(
            Modifier
                .offset(x = offset)
                .shadow(2.dp, CircleShape)
                .size(20.dp)
                .clip(CircleShape)
                .background(if (checked) MesColors.Purple else Color(0xFFF1F1F1)),
        )
    }
}

@Preview
@Composable
private fun LegacyComponentsPreview() {
    AppTheme {
        Column(modifier = Modifier.greenGradientBackground().padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            MesTitleBand("Espacio Afro")
            SectionBanner("Ventajas para soci@s")
            MesButton("Entrar", onClick = {})
            MesButton("Aplicar filtros", onClick = {}, green = true)
            NodeButton("Región de Murcia", onClick = {})
            NodeButton("Madrid", onClick = {}, selected = true)
            WhiteCard { BoxedTextField("", {}, "Contraseña", isPassword = true) }
        }
    }
}
