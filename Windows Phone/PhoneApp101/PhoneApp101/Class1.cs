using System;
using System.Net;
using System.Windows;
using System.Windows.Controls;
using System.Windows.Documents;
using System.Windows.Ink;
using System.Windows.Input;
using System.Windows.Media;
using System.Windows.Media.Animation;
using System.Windows.Shapes;
using System.Runtime.Serialization;
using System.Collections.Generic;
using System.Device.Location;
using Microsoft.Phone.Scheduler;
using Microsoft.Phone.Shell;

namespace PhoneApp101
{


    [DataContract]
    public class DepartureList
    {

        [DataMember]
        public List<String> allDep { get; set; }
        [DataMember]
        public List<String> subwayNames { get; set; }
        

        static void webClient_OpenReadCompleted(object sender, OpenReadCompletedEventArgs e)
        {

            if (e.Cancelled) return;
            if (e.Error != null)
            {
                MessageBox.Show("An error occured while fetching data. Please check your network connectivity and try again later.");
                SystemTray.ProgressIndicator.IsVisible = false;
                return;
            }


            DepartureList s = new DepartureList();
            System.Runtime.Serialization.Json.DataContractJsonSerializer serializer = new System.Runtime.Serialization.Json.DataContractJsonSerializer(s.GetType());
            s = serializer.ReadObject(e.Result) as DepartureList;

            ListBox ls = e.UserState as ListBox;
            ls.Items.Clear();

            if( s.allDep != null)
            foreach (String item in s.allDep)
            {
                CheckBox v = new CheckBox();
                if (item.Length > 2)
                {
                    v.Content = item;
                    ls.Items.Add(v);
                }
               // MessageBox.Show(item);
            }

            if( s.subwayNames != null)
            foreach (String item in s.subwayNames)
            {
                RadioButton b = new RadioButton();             
                b.Content = item;
                ls.Items.Add(b);
                // MessageBox.Show(item);
            }

            if( (s.allDep == null || s.allDep.Count == 0) && (s.subwayNames == null || s.subwayNames.Count == 0) ) {
                 MessageBox.Show("No departures where found from this stop. Are you trying to fetch subway traffic from a stop that has no subway? Please select another stop and try again.");
            }

            SystemTray.ProgressIndicator.IsVisible = false;
            

        }

     

        public static void FetchDep(String sid, ListBox list, bool metro)
        {
            SystemTray.ProgressIndicator.IsVisible = true;
            SystemTray.ProgressIndicator.Text = "Fetching departures..";
            WebClient w = new WebClient();
            w.OpenReadCompleted += new OpenReadCompletedEventHandler(webClient_OpenReadCompleted);
            String url = null;
            if( metro )
                url = "http://anka.locutus.se/F?sid=" + sid + "&t=1&a=1&wp=1";
            else
                url = "http://anka.locutus.se/F?sid=" + sid + "&t=3&a=1&wp=1";
                
            w.OpenReadAsync(new Uri(url), list);
        }
    }







  
    [DataContract]
    public  class Suggestion{
            [DataMember]
            public string name { get; set; }
            [DataMember]
            public string sid { get; set; }
            [DataMember]
            public string type { get; set; }

            public override string ToString()
            {
                return name;
            }
    }

    [DataContract]
    public class SuggestionItem
    {
         [DataMember]
         public List<Suggestion> suggestions { get; set; }
      

        static void webClient_OpenReadCompleted(object sender, OpenReadCompletedEventArgs e)
        {
            if (e.Cancelled) return;
            if (e.Error != null)
            {
                MessageBox.Show("An error occured while fetching data. Please check your network connectivity and try again later.");
                return;
            }


            SuggestionItem s = new SuggestionItem();
            System.Runtime.Serialization.Json.DataContractJsonSerializer serializer = new System.Runtime.Serialization.Json.DataContractJsonSerializer(s.GetType());
            s = serializer.ReadObject(e.Result) as SuggestionItem;

            ls.Items.Clear();
            foreach(Suggestion item in s.suggestions) {
                ls.Items.Add(item);
               // MessageBox.Show(item.name);
            }
           ls.Visibility = System.Windows.Visibility.Visible;
         
        }

        private static ListBox ls;

        public static void SuggestItems(String q, ListBox list, bool metro)
        {
            WebClient w = new WebClient();
            ls = list;
            w.OpenReadCompleted += new OpenReadCompletedEventHandler(webClient_OpenReadCompleted);
            if( !metro ) 
                w.OpenReadAsync(new Uri("http://anka.locutus.se/P?q="+q));
            else
                w.OpenReadAsync(new Uri("http://anka.locutus.se/P?t=1&q=" + q));         
        }
    }

    
}
