import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp

@Composable
fun BigButton(modifier  : Modifier = Modifier,onClick : () -> Unit, drawable : Int, description : String,available : Boolean){

    IconButton(
        enabled = available,
        onClick = onClick,
        modifier = modifier.background(MaterialTheme.colorScheme.primary, CircleShape).border(width = 3.dp , color = MaterialTheme.colorScheme.onPrimary, shape = CircleShape)
    ){
        Icon(
            modifier = Modifier.size(45.dp),
            painter = painterResource(drawable),
            contentDescription = description,
            tint = MaterialTheme.colorScheme.onPrimary
        )
    }
}