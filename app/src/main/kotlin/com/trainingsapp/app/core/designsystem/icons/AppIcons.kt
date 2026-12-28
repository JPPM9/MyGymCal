package com.trainingsapp.app.core.designsystem.icons

import androidx.compose.material.icons.outlined.QrCodeScanner
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.SwapHoriz
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.ArrowForward
import androidx.compose.material.icons.automirrored.outlined.List
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Lightbulb
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.ArrowDownward
import androidx.compose.material.icons.outlined.ArrowUpward
import androidx.compose.material.icons.outlined.CalendarToday
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.material.icons.outlined.DragHandle
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.FilterList
import androidx.compose.material.icons.outlined.FitnessCenter
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Link
import androidx.compose.material.icons.outlined.LocalFireDepartment
import androidx.compose.material.icons.outlined.Pause
import androidx.compose.material.icons.outlined.Restaurant
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Stop
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.material.icons.outlined.Archive
import androidx.compose.material.icons.outlined.FileUpload
import androidx.compose.material.icons.outlined.FileDownload
import androidx.compose.material.icons.outlined.MoreVert
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Remove
import androidx.compose.material.icons.outlined.MonitorWeight
import androidx.compose.material.icons.outlined.Flag
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.outlined.EmojiEvents
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.ExpandLess
import androidx.compose.material.icons.outlined.ExpandMore

// Zentrale Sammlung der in der App verwendeten Icons. Screens referenzieren nie
// direkt Icons.*, damit ein späterer Icon-Wechsel an einer Stelle möglich bleibt.
object AppIcons {
    val Dashboard = Icons.Outlined.Dashboard
    val Plans = Icons.AutoMirrored.Outlined.List
    val Exercises = Icons.Outlined.FitnessCenter
    val History = Icons.Outlined.History
    val Calories = Icons.Outlined.Restaurant
    val Settings = Icons.Outlined.Settings

    val Add = Icons.Outlined.Add
    val Remove = Icons.Outlined.Remove
    val Edit = Icons.Outlined.Edit
    val Delete = Icons.Outlined.Delete
    val Archive = Icons.Outlined.Archive
    val Duplicate = Icons.Outlined.ContentCopy
    val Swap = Icons.Outlined.SwapHoriz
    val Search = Icons.Outlined.Search
    val Scan = Icons.Outlined.QrCodeScanner
    val Filter = Icons.Outlined.FilterList
    val Check = Icons.Outlined.Check
    val Close = Icons.Outlined.Close
    val Back = Icons.AutoMirrored.Outlined.ArrowBack
    val Weiter = Icons.AutoMirrored.Outlined.KeyboardArrowRight
    val Info = Icons.Outlined.Info
    val MoreVert = Icons.Outlined.MoreVert

    val MoveDown = Icons.Outlined.ArrowDownward
    val DragHandle = Icons.Outlined.DragHandle
    val Superset = Icons.Outlined.Link

    val Play = Icons.Outlined.PlayArrow
    val Pause = Icons.Outlined.Pause
    val Stop = Icons.Outlined.Stop
    val Timer = Icons.Outlined.Timer
    val Suggestions = Icons.Outlined.Lightbulb
    val Profile = Icons.Outlined.Person

    // Trend gegenüber dem letzten Training (Satzzeile)
    val TrendUp = Icons.Outlined.ArrowUpward
    val TrendFlat = Icons.AutoMirrored.Outlined.ArrowForward
    val TrendDown = Icons.Outlined.ArrowDownward

    val CalendarToday = Icons.Outlined.CalendarToday
    val Streak = Icons.Outlined.LocalFireDepartment

    val Export = Icons.Outlined.FileUpload
    val Import = Icons.Outlined.FileDownload

    val BodyMetrics = Icons.Outlined.MonitorWeight
    val Goals = Icons.Outlined.Flag
    val Statistics = Icons.Outlined.BarChart
    val Achievements = Icons.Outlined.EmojiEvents
    val Locked = Icons.Outlined.Lock
    val ExpandMore = Icons.Outlined.ExpandMore
    val ExpandLess = Icons.Outlined.ExpandLess
}
