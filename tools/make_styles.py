"""Writes res/values/values.xml from the table in Theme.java, so sliders and system bars match each theme."""
import re
t = open('src/vn/local/sleepspot/Theme.java').read()
x = '<resources>\n  <color name="card">#1A2145</color>\n'
for n, l, bg, card, acc in re.findall(r'R\.style\.(\w+), (true|false), 0x(\w+), 0x(\w+), 0x(\w+),', t):
    x += f'''  <style name="{n}" parent="@android:style/Theme.DeviceDefault.{'Light.' if l == 'true' else ''}NoActionBar">
    <item name="android:colorAccent">#{acc}</item><item name="android:windowBackground">@color/bg{n}</item>
    <item name="android:statusBarColor">#{bg}</item><item name="android:navigationBarColor">#{card}</item>
    <item name="android:windowLightStatusBar">{l}</item><item name="android:windowLightNavigationBar">{l}</item>
    <item name="android:forceDarkAllowed">false</item>
  </style>
  <color name="bg{n}">#{bg}</color>
'''
open('res/values/values.xml', 'w').write(x + '</resources>\n')
