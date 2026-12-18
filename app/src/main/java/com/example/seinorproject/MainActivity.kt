package com.example.seinorproject

// imports
import android.content.Context
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextField
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.edit
import com.example.seinorproject.ui.theme.SeinorProjectTheme
import kotlin.math.pow


// sets up class and when the code is started it says where to start
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            SeinorProjectTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    CalculatorLayout()
                }
            }
        }
    }
}


@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CalculatorLayout() {

    // 1. holds the context and prefs
    val context = LocalContext.current
    val prefs = remember { context.getSharedPreferences("calc_prefs", Context.MODE_PRIVATE) }

    // 2. UI, Menu & Bottom Sheet States
    var menuExpanded by remember { mutableStateOf(false) }
    var resetSubMenuExpanded by remember { mutableStateOf(false) }
    var showInstructions by remember { mutableStateOf(false) }
    var showHistory by remember { mutableStateOf(false) }
    var historySearchQuery by remember { mutableStateOf("") }
    val sheetState = rememberModalBottomSheetState()

    // 3. Calculator Inputs, Saved Variables, savedPinned & pinned list + the History List

    // inputs and operation such as + - * /
    var firstInput by remember { mutableStateOf(prefs.getString("first_input", "") ?: "") }
    var secondInput by remember { mutableStateOf(prefs.getString("second_input", "") ?: "") }
    var selectedOperation by remember { mutableStateOf(prefs.getString("selected_op", "+") ?: "+") }


    // variables x y and z
    val variable = remember {
        mutableStateMapOf(
            "x" to prefs.getFloat("var_x", 0f).toDouble(),
            "y" to prefs.getFloat("var_y", 0f).toDouble(),
            "z" to prefs.getFloat("var_z", 0f).toDouble()
        )
    }

    //takes the full calculation, and it's result then puts it into a list which is the history
    val historyList = remember {
        val saved = prefs.getString("history_data", "") ?: ""
        val items = if (saved.isBlank()) emptyList() else saved.split("||")
        mutableStateListOf<String>().apply { addAll(items) }
    }


    // savedPinned and pinnedList together
    //do the something as historyList but puts them in the pinned calculations list at the top

    val savedPinned = remember {
       prefs.getString("pinned_history_list","") ?:  ""
    }


    val pinnedList = remember {
        mutableStateListOf<String>().apply{
            if (savedPinned.isNotEmpty()) {
                addAll(savedPinned.split("||").filter { it.isNotEmpty() })
            }
        }
    }

    // 4. Derived Calculation Values
    // converts text inputs to numbers for calculation
    val num1 = firstInput.toDoubleOrNull() ?: 0.0
    val num2 = secondInput.toDoubleOrNull() ?: 0.0
    val result = calculateResult(num1, num2, selectedOperation)


    //saves inputs and operator
    // 5. Auto-Save Side Effect for Inputs & Operator
    LaunchedEffect(firstInput, secondInput, selectedOperation) {
        prefs.edit {
            putString("first_input", firstInput)
            putString("second_input", secondInput)
            putString("selected_op", selectedOperation)

        }
    }

    //shows the instructions on start up
    LaunchedEffect(Unit) {
        showInstructions = true
    }


    // 6. Helper Functions

    //makes the entries that are put into the History
    fun recordHistory() {
        if ((firstInput.isNotBlank() || secondInput.isNotBlank()) &&
            result != "cannot divide by zero" &&
            result != "Error"
        ) {
            val n1 = firstInput.ifBlank { "0" }
            val n2 = secondInput.ifBlank { "0" }
            val entry = "$n1 $selectedOperation $n2 = $result"
            historyList.remove(entry)

            if (selectedOperation == "+" || selectedOperation == "*") {
                val reversedEntry = "$n2 $selectedOperation $n1 = $result"
                historyList.remove(reversedEntry)
            }

            historyList.add(0, entry)
            prefs.edit { putString("history_data", historyList.joinToString("||")) }
        }
    }

    //resets the variables X Y and Z
    fun resetVariable(name: String) {
        variable[name] = 0.0
        prefs.edit { putFloat("var_$name", 0f) }
    }

    // saves the pinned calculations and regular history to device storage
    fun savePinned() {
        prefs.edit{
            putString("pinned_history_list",pinnedList.joinToString("||"))
            putString("history_data",historyList.joinToString("||"))
        }
    }

    //toggles the pins on and off
    // toast makes a small temporary message bubble the bottom of the screen for about 2 seconds,
    //then fades
    fun togglePin(item: String) {
        if (pinnedList.contains(item)) {
            pinnedList.remove(item)
            historyList.add(0,item)
        } else{
            if ( pinnedList.size >= 6) {
                Toast.makeText(
                    context,
                    "Maximum of 6 pins reached. Unpin one first.",
                    Toast.LENGTH_SHORT
                ).show()
                return
            }
            historyList.remove(item)
            pinnedList.add(0,item)
        }

        savePinned()
    }

    //Deletes entries in the history
    fun deleteHistoryItem(item: String) {
        pinnedList.remove(item)
        historyList.remove(item)
        savePinned()
    }


  // end of variables and helper functions

    // provides padding and if needed allows for a vertical scroll bar

    //main column everything is in
    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .safeDrawingPadding()
            .imePadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {

        // the three lines in the top right
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 16.dp, top = 40.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Calculator", fontSize = 20.sp
            )
            Box {
                IconButton(onClick = { menuExpanded = true }) {
                    val iconColor = MaterialTheme.colorScheme.onBackground
                    Canvas(modifier = Modifier.size(24.dp)) {
                        val strokeWidth = 2.5.dp.toPx()
                        val yPositions =
                            listOf(size.height * 0.25f, size.height * 0.5f, size.height * 0.75f)
                        yPositions.forEach { y ->
                            drawLine(
                                color = iconColor,
                                start = Offset(0f, y),
                                end = Offset(size.width, y),
                                strokeWidth = strokeWidth,
                                cap = StrokeCap.Round
                            )
                        }
                    }
                }


                // the history button that opens the history
                DropdownMenu(
                    expanded = menuExpanded,
                    onDismissRequest = { menuExpanded = false }
                ) {
                    DropdownMenuItem(
                        text = { Text("History (${pinnedList.size + historyList.size})") },
                        onClick = {
                            menuExpanded = false
                            showHistory = true
                        }
                    )
                    // help button that opens the instructions
                    DropdownMenuItem(
                        text = { Text("Help") },
                        onClick = {
                            menuExpanded = false
                            showInstructions = true
                        }
                    )

                    // the gray line that separates the reset Variables and the
                    // history + help buttons
                    HorizontalDivider()

                    //the reset Variables dropDown
                    Box {

                        // sets the text you see that is separated from the
                        // history and help buttons
                        DropdownMenuItem(
                            text = { Text("reset Variables ▸") },
                            onClick = { resetSubMenuExpanded = true }
                        )

                        // expands and closes the drop-down
                        DropdownMenu(
                            expanded = resetSubMenuExpanded,
                            onDismissRequest = { resetSubMenuExpanded = false }

                        ) {

                            // the button that resets the X variable only
                            DropdownMenuItem(
                                text = { Text("reset x") },
                                onClick = {
                                    resetVariable("x")
                                    resetSubMenuExpanded = false
                                    menuExpanded = false
                                }
                            )

                            // the button that resets the Y variable only
                            DropdownMenuItem(
                                text = { Text("reset y") },
                                onClick = {
                                    resetVariable("y")
                                    resetSubMenuExpanded = false
                                    menuExpanded = false
                                }
                            )

                            // the button that resets the Z variable only
                            DropdownMenuItem(
                                text = { Text("reset z") },
                                onClick = {
                                    resetVariable("z")
                                    resetSubMenuExpanded = false
                                    menuExpanded = false
                                }
                            )

                            //the line that divides the individual variable rest buttons from
                            // the one that resets all of them
                            HorizontalDivider()

                            // the button that resets all the variables X Y and Z
                            DropdownMenuItem(
                                text = { Text("reset All") },
                                onClick = {
                                    resetVariable("x")
                                    resetVariable("y")
                                    resetVariable("z")
                                    resetSubMenuExpanded = false
                                    menuExpanded = false
                                }
                            )
                        }
                    }
                }
            }
        }




        // first input field
        EditNumberField(
            label = "First Input",
            symbol = "#",
            value = firstInput,
            onValueChange = { firstInput = it },
            keyboardOptions = KeyboardOptions(
                keyboardType = KeyboardType.Number,
                imeAction = ImeAction.Default
            ),
            modifier = Modifier
                .padding(bottom = 32.dp)
                .fillMaxWidth()
        )

        // second input field
        EditNumberField(
            label = "Second Input",
            symbol = "#",
            value = secondInput,
            onValueChange = { secondInput = it },
            keyboardOptions = KeyboardOptions(
                keyboardType = KeyboardType.Number,
                imeAction = ImeAction.Default
            ),
            modifier = Modifier
                .padding(bottom = 32.dp)
                .fillMaxWidth()
        )


        // the row of operators + add, - subtract, / divide, * multiply, ^ power of, % present of
        // and makes them interactable
        Row(
            // sets the colors for the buttons that show which operator you are using
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 20.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            listOf("+", "-", "*", "÷", "%", "^").forEach { op ->
                val isSelected = selectedOperation == op
                Button(
                    onClick = { selectedOperation = op },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (isSelected) MaterialTheme.colorScheme.primary
                        else MaterialTheme.colorScheme.secondaryContainer,
                        contentColor = if (isSelected) MaterialTheme.colorScheme.onPrimary
                        else MaterialTheme.colorScheme.onSecondaryContainer
                    ),
                    modifier = Modifier.weight(1f)
                ) {
                    Text(text = op, fontSize = 15.sp)
                }
            }
        }

        // adds space between the lists
        Spacer(modifier = Modifier.height(16.dp))

        // Tap to store the current result into x, y, or z    save
        // the row of buttons that saves it's corresponding variable when clicked/Tapped
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            listOf("x", "y", "z").forEach { varName ->
                OutlinedButton(
                    onClick = {
                        recordHistory()
                        result.toDoubleOrNull()?.let { numericAnswer ->
                            variable[varName] = numericAnswer
                            prefs.edit { putFloat("var_$varName", numericAnswer.toFloat()) }
                        }
                    },
                    modifier = Modifier.weight(1f)
                ) {
                    Text("save $varName")
                }
            }
        }

        // Tap to use the current value of x, y, or z
        //the row of buttons that uses automatically puts the value of it's corresponding variable
        // and puts it into the firstInput field
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            listOf("x", "y", "z").forEach { varName ->
                OutlinedButton(
                    onClick = {
                        val saved = variable[varName] ?: 0.0
                        firstInput = saved.toString().removeSuffix(".0")
                    },
                    modifier = Modifier.weight(1f)
                ) {
                    Text("use $varName")
                }

            }
        }

        // Shows what x, y, and z's current values are
        Text(
            text = "x = ${variable["x"].toString().removeSuffix(".0")}   " +
                    "y = ${variable["y"].toString().removeSuffix(".0")}   " +
                    "z = ${variable["z"].toString().removeSuffix(".0")}",
            fontSize = 20.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        //puts space between the text that shows the values of the variables and the result
        Spacer(modifier = Modifier.height(5.dp))

        // the result at the bottom
        Text(
            text = "result: $result",
            fontSize = 32.sp,
            fontWeight = FontWeight.Bold
        )

        // puts space between the result and the save + clear buttons
        Spacer(modifier = Modifier.height(19.dp))

        // the row that contains the save and clear buttons at the bottom of the screen
        Row(
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {

            // the save button at the bottom
            OutlinedButton(
                onClick = {
                    recordHistory()
                }
            ) {
                Text("save")
            }

            // the clear button at the bottom
            OutlinedButton(
                onClick = {
                    firstInput = ""
                    secondInput = ""
                    selectedOperation = "+"

                    variable["x"] = 0.0
                    variable["y"] = 0.0
                    variable["z"] = 0.0
                }
            ) {
                Text("clear")
            }
        }
    }

    // the bottom drawer that has the instructions in it
    if (showInstructions) {
        ModalBottomSheet(
            onDismissRequest = { showInstructions = false }
        ) {

            // the wrapper for the instructions
            Column(
                modifier = Modifier
                    .padding(24.dp, 12.dp)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)

            ) {

                // the text How to use
                Text(
                    text = " How to use",
                    fontWeight = FontWeight.Bold,
                    fontSize = 19.sp,
                    color = MaterialTheme.colorScheme.onSecondaryContainer
                )

                // puts space between the how to use text and the instructions
                Spacer(modifier = Modifier.height(5.dp))

                // the instructions
                Text(
                    text = "• Type numbers in both boxes and tap an operator" +
                            "  (+, -, *, ÷, %, ^).\n" +
                            "• Tap 'Save x/y/z' to store your answer.\n" +
                            "• Tap 'Use x/y/z' to plug a saved value into an input.\n" +
                            "• When you finish your equation press save to save it" +
                            "  to your history you can" +
                            " (tap any saved item to reuse its answer).\n" +
                            "• Tap the 3 lines (☰) to view a set of buttons\n" +
                            "•  the first one history will tell you how many entries are" +
                            "  in your history and when tapped will show your history\n" +
                            " where you can search equations, tap the ☆ to pin up to" +
                            " 6 favorites, and tap the ✕ to delete an entry/equation from" +
                            " history\n"+
                            "•  the second one help will show the instructions again\n " +
                            "•  the third thing you see is another drop down menu that" +
                            "  will reveal 4 more buttons\n"+
                            "• the first of those 4 buttons will reset just the x variable\n"+
                            "• the second one resets just the y variable\n"+
                            "• the third one resets just the z variable\n"+
                            "• the fourth and final one resets all the variables\n",
                    fontSize = 13.sp,
                    color = MaterialTheme.colorScheme.onSecondaryContainer
                )

                // puts space between the instructions and the button at the bottom of the drawer
                Spacer(modifier = Modifier.height(5.dp))

                // the got it button at the bottom of the drawer that closes the drawer when
                // clicked/Tapped
                Button(
                    onClick = { showInstructions = false },
                    modifier = Modifier.align(Alignment.End)
                ) {
                    Text("Got it")
                }
            }
        }
    }

    
    // bottom drawer for the history
    if (showHistory) {
        ModalBottomSheet(
            onDismissRequest = { showHistory = false },
            sheetState = sheetState
        ) {

            // column that holds the search bar, pins, and history
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp, vertical = 16.dp)
            ) {

                //the row at the top of the history drawer that contains the title and the
                // clear history button
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {

                    //the title at the top of the history drawer
                    Text(
                        text = "Calculation History",
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold
                    )
                    if (historyList.isNotEmpty()) {

                        // the clear all button that clears the history but not the pins
                        TextButton(
                            onClick = {
                                historyList.clear()
                                (prefs.edit()
                                    .remove("history_data")
                                    .apply())
                            }
                        ) {
                            Text("Clear All")
                        }
                    }
                }

                // Pinned Ctrl + F Style Search Bar
                if (historyList.isNotEmpty()) {
                    OutlinedTextField(
                        value = historySearchQuery,
                        onValueChange =  { historySearchQuery = it },
                        placeholder = { Text("find in History ...")},
                        singleLine = true,
                        trailingIcon = {
                            if (historySearchQuery.isNotEmpty()) {
                                TextButton(onClick = { historySearchQuery = "" }) {
                                    Text("✕")
                                }
                            }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 8.dp)
                    )
                }

                //puts space between the search bar and the pinned (#/6)
                Spacer(modifier = Modifier.height(12.dp))

                // says that 2+2 is the same as 2 + 2 the public version
                val cleanQuery = historySearchQuery.replace(" ","")

                //searches your pins for what is in the search bar
                val filteredPinned = remember(historySearchQuery, pinnedList.size) {
                    if (historySearchQuery.isBlank()) pinnedList.toList()
                    else pinnedList.filter { item ->
                        item.contains(historySearchQuery, ignoreCase = true) ||
                                item.replace(" ", "").contains(cleanQuery, ignoreCase = true)
                    }
                }
                // searches the regular history for what is in the search bar
                val filteredHistory = if (historySearchQuery.isBlank()) {
                    historyList
                } else {

                    //Local version of cleanQuery locked inside this else block; used only here and
                    // discarded at the end of it's use
                    val cleanQuery = historySearchQuery.replace(" ", "")
                    historyList.filter { item ->
                        item.contains(historySearchQuery, ignoreCase = true) ||
                            item.replace(" ", "").contains(cleanQuery, ignoreCase = true)
                    }
                }

                //makes text appear if no pins or enters in history
                if (pinnedList.isEmpty() && historyList.isEmpty()) {
                    Text(
                        text = "No saved calculations yet. Tap the 'Save' button after calculating to log an entry.",
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(vertical = 24.dp)
                    )
                }

                 // makes text appear if what is in the search bar is not in the pins or the history
                 else if (filteredPinned.isEmpty() && filteredHistory.isEmpty()) {
                    Text(
                        text = "No matching calculations for \"$historySearchQuery\".",
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(vertical = 24.dp)
                    )

                }else {

                    // the container/ wrapper for the pins and regular history
                    LazyColumn(
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.padding(bottom = 24.dp)
                    ) {

                        //if you have pins it makes text appear saying how many out of the max
                        // number of pins you have
                        if (filteredPinned.isNotEmpty()) {
                            item {
                                Text(
                                    text = "Pinned (${pinnedList.size}/6)",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.padding(top = 12.dp, bottom = 4.dp)
                                )
                            }

                           //says that the star needs to be filled in because it is a pin
                            items(filteredPinned) { item ->
                                HistoryRowItem(
                                    item = item,
                                    isPinned = true,
                                    searchQuery = historySearchQuery,
                                    onTogglePin = {togglePin(item) },
                                    onDelete = { deleteHistoryItem(item) },
                                    onSelect = {
                                        val savedResult = item.substringAfter("= ").trim()
                                        firstInput = savedResult
                                        secondInput = " "
                                        showHistory = false
                                        historySearchQuery = " "
                                    }

                                )
                            }
                        }

                        //if you have calculations in your history it makes a small header appear
                        // it will say recent
                        if (filteredHistory.isNotEmpty()) {
                            item {
                                Text(
                                    text = "recent",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.padding(top = 12.dp, bottom = 4.dp)
                                )
                            }

                            //says that the star should not be filled in because it is not a pin
                            items(filteredHistory) { item ->
                                HistoryRowItem(
                                    item = item,
                                    isPinned = false,
                                    searchQuery = historySearchQuery,
                                    onTogglePin = {togglePin(item) },
                                    onDelete = { deleteHistoryItem(item) },
                                    onSelect = {
                                        val savedResult = item.substringAfter("= ").trim()
                                        firstInput = savedResult
                                        secondInput = ""
                                        showHistory = false
                                        historySearchQuery = ""
                                    }

                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

//history row gives the pinned or Starred calculations their own row
@Composable
fun HistoryRowItem(
    item: String,
    isPinned: Boolean,
    searchQuery: String,
    onTogglePin: () -> Unit,
    onDelete: () -> Unit,
    onSelect: () -> Unit
){
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable { onSelect() }
                .padding(vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // the star
            IconButton(onClick = onTogglePin) {
                Text(
                    text = if (isPinned) "★" else "☆",
                    fontSize = 20.sp,
                    color = if (isPinned) MaterialTheme.colorScheme.primary
                    else MaterialTheme.colorScheme.outlineVariant
                )
            }
            // the equation
            Text(
                text = buildHighlightText(text = item, query = searchQuery),
                fontSize = 20.sp,
                modifier = Modifier.weight(1f)
            )

            // the delete x button to delete the entry
            IconButton(onClick = onDelete) {
                Text(
                    text = "✕",
                    fontSize = 20.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        // separates the entries
        HorizontalDivider()
    }
}


// highlights matching charters inside the history as you type in the search bar while
// ignoring case
@Composable
fun buildHighlightText(text: String, query: String): AnnotatedString {
    val cleanQuery = query.replace(" ", "")
    if (cleanQuery.isBlank()) return AnnotatedString(text)

    val highlightColor = MaterialTheme.colorScheme.primaryContainer
    val highlightTextColor = MaterialTheme.colorScheme.onPrimaryContainer

    return buildAnnotatedString {
        append(text)

        val indexMap = mutableListOf<Int>()
        val cleanText = buildString {
            text.forEachIndexed { index, char ->
                if(char != ' ') {
                    append(char)
                    indexMap.add(index)

                }
            }
        }

        var searchStart = 0
        while (searchStart < cleanText.length) {
            val matchIndex = cleanText.indexOf(cleanQuery, startIndex = searchStart,
                ignoreCase = true)
            if (matchIndex == -1) break

            val realStart = indexMap[matchIndex]
            val realEnd = indexMap[matchIndex + cleanQuery.length-1] +1

            addStyle(
                style = SpanStyle(
                    background = highlightColor,
                    color = highlightTextColor,
                    fontWeight = FontWeight.Bold
                ),
                start = realStart,
                end = realEnd
            )
            searchStart = matchIndex + cleanQuery.length
        }
    }
}

//  reusable UI component (composable) for the number input field
@Composable
fun EditNumberField(
    label: String,
    symbol: String,
    keyboardOptions: KeyboardOptions,
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    TextField(
        leadingIcon = { Text(text = symbol, fontSize = 20.sp) },
        value = value,
        onValueChange = onValueChange,
        singleLine = true,
        label = { Text(label) },
        keyboardOptions = keyboardOptions,
        modifier = modifier
    )
}

// dose the calculations and then returns the results
@Composable
private fun calculateResult(
    num1: Double,
    num2: Double,
    operation: String
): String {
    val answer = when (operation){
        "+" -> num1 + num2
        "-" -> num1 - num2
        "*" -> num1 * num2
        "÷" -> {
            if(num2 == 0.0) return "can not divide by zero"
            num1 / num2
        }

        "%" -> (num1 /100.0) * num2
        "^" -> num1.pow(num2)
        else -> 0.0
    }
    return answer.toString().removeSuffix(".0")
}





//creates the preview so you can see it without running it
@Preview(showBackground = true)
@Composable
fun GreetingPreview() {
    SeinorProjectTheme {
        CalculatorLayout()
    }
}