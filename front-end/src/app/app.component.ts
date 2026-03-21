import { Component, OnInit } from '@angular/core';
import { RouterOutlet } from '@angular/router';
import { DataService } from './data.service';
import { FormsModule } from '@angular/forms';

@Component({
  selector: 'app-root',
  standalone: true,
  imports: [RouterOutlet,FormsModule],
  templateUrl: './app.component.html',
  styleUrl: './app.component.css'
})
export class AppComponent implements OnInit {
  message = "this is da init message"

  constructor( private dataService:DataService){}
  title = 'front-end';
  newReviewText = '';
  status = ""

sendReviewToDatabase(){
if(!this.newReviewText) {console.log("empty review")
  return;
}
this.dataService.submitReview(this.newReviewText).subscribe({
  next: (response => {
    this.status = response.message
    this.newReviewText = ''
  }),
  error: (error)=>{
    console.log('error ',error);
    this.status = "failed"
    
  }

})
console.log(this.status);
this.status = ''

}


  ngOnInit(): void {
      this.dataService.getHelloMessage().subscribe({
        next:(response)=>{
          this.message = response.message;
          console.log(" able to get a handshake with the server ");

        },
        error: (error)=>{
          console.log("Failed" ,error)
        }
      })
  }

}
